package io.freedriver.architecture;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.tngtech.archunit.core.domain.JavaClass;

/**
 * Which output a class was compiled in, and the role that class's package names. The role comes
 * from the package for a directory and for a jar. The location answers only whether the class is
 * in the module under test: {@code target/classes} of that module. A jar is another module. A
 * class with no resolvable location stays unresolved.
 *
 * <p>The role is {@code io.freedriver.<project>[.<area>]} followed by {@code api},
 * {@code impl.<name>} or {@code service}, and every package below that segment. A package that
 * matches a utility prefix the consumer supplied is utility code. A package that names neither,
 * in a jar, is a third-party library.
 */
final class ModuleOwnership {

    enum Role {
        API, IMPL, UTILITY, SERVICE
    }

    enum Kind {
        OURS, THIRD_PARTY, UNRESOLVED
    }

    /**
     * One resolved owner. {@code modulePath} is the output directory the caller can name the module
     * by. {@code packageRole} is empty when the package names none. {@code effectiveRole} is the
     * package role, or utility when a prefix matches, or null when the class has no role.
     */
    record Owned(Kind kind, String modulePath, String detail, Optional<Role> packageRole, Role effectiveRole) {

        static Owned ours(String modulePath) {
            return new Owned(Kind.OURS, modulePath, modulePath, Optional.empty(), null);
        }

        /** A jar. {@code path} is that jar, used when a violation names the module. */
        static Owned thirdParty(String path) {
            return new Owned(Kind.THIRD_PARTY, path, path, Optional.empty(), null);
        }

        static Owned unresolved(String detail) {
            return new Owned(Kind.UNRESOLVED, "", detail, Optional.empty(), null);
        }

        /**
         * This location's owner for a class in {@code pkg}. The package decides the role. The
         * location, already on this owner, decides the module.
         */
        Owned inPackage(String pkg, List<String> utilityPackages) {
            Optional<Role> named = ModuleOwnership.packageRole(pkg);
            if (named.isPresent()) {
                return new Owned(kind, modulePath, detail, named, named.get());
            }
            if (matchesUtility(pkg, utilityPackages)) {
                return new Owned(kind, modulePath, detail, Optional.empty(), Role.UTILITY);
            }
            return this;
        }

        boolean ours() {
            return kind == Kind.OURS;
        }

        boolean is(Role role) {
            return effectiveRole == role;
        }

        boolean sameModule(Owned other) {
            return kind == Kind.OURS && other.kind == Kind.OURS && modulePath.equals(other.modulePath);
        }
    }

    private final List<String> utilityPackages;
    private final ConcurrentHashMap<String, Owned> cache = new ConcurrentHashMap<>();

    private ModuleOwnership(List<String> utilityPackages) {
        this.utilityPackages = List.copyOf(utilityPackages);
    }

    /** Ownership for the utility prefixes a consuming test supplies, in description order. */
    static ModuleOwnership of(List<String> utilityPackages) {
        return new ModuleOwnership(utilityPackages);
    }

    List<String> utilityPackages() {
        return utilityPackages;
    }

    /** Fixtures are real class files, so nothing is overlaid by name. */
    boolean overlaid(JavaClass type) {
        return false;
    }

    /** The class's output, with the role its package gives it. */
    Owned classify(JavaClass type) {
        return cache.computeIfAbsent(type.getName(), name -> type.getSource()
                        .map(source -> classifyUri(source.getUri()))
                        .orElseGet(() -> Owned.unresolved(name)))
                .inPackage(type.getPackageName(), utilityPackages);
    }

    /** The output that owns a location. The class role is added by {@link Owned#inPackage}. */
    Owned classifyUri(URI uri) {
        if (uri == null) {
            return Owned.unresolved("no location");
        }
        if ("jar".equals(uri.getScheme())) {
            String ssp = uri.getSchemeSpecificPart();
            int bang = ssp.indexOf('!');
            String filePart = bang < 0 ? ssp : ssp.substring(0, bang);
            return Owned.thirdParty(Path.of(URI.create(filePart)).toAbsolutePath().normalize().toString());
        }
        if ("file".equals(uri.getScheme())) {
            return classifyFile(Path.of(uri));
        }
        return Owned.unresolved(uri.toString());
    }

    private static Owned classifyFile(Path path) {
        int names = path.getNameCount();
        for (int i = 0; i < names - 1; i++) {
            String name = path.getName(i).toString();
            String next = path.getName(i + 1).toString();
            if ("target".equals(name) && ("classes".equals(next) || "test-classes".equals(next))) {
                Path output = path.getRoot() == null
                        ? path.subpath(0, i + 2)
                        : path.getRoot().resolve(path.subpath(0, i + 2).toString());
                return Owned.ours(output.normalize().toString());
            }
        }
        return Owned.unresolved(path.toString());
    }

    /**
     * The role a package names: {@code io.freedriver.<project>} or
     * {@code io.freedriver.<project>.<area>}, then {@code api}, {@code service} or {@code impl.<name>}.
     * Packages below the role segment take the same role. {@code impl} with no name segment, a second
     * area segment, and a package with no project segment name no role.
     */
    static Optional<Role> packageRole(String pkg) {
        int at = roleSegment(pkg);
        if (at < 0) {
            return Optional.empty();
        }
        return Optional.of(switch (pkg.split("\\.")[at]) {
            case "api" -> Role.API;
            case "service" -> Role.SERVICE;
            default -> Role.IMPL;
        });
    }

    /** Index of the role segment, or -1. The project is segment 2, so the role is segment 3 or 4. */
    private static int roleSegment(String pkg) {
        String[] segments = pkg.split("\\.");
        if (segments.length < 4 || !"io".equals(segments[0]) || !"freedriver".equals(segments[1])) {
            return -1;
        }
        for (int at = 3; at <= 4 && at < segments.length; at++) {
            switch (segments[at]) {
                case "api", "service" -> {
                    return at;
                }
                case "impl" -> {
                    return at + 1 < segments.length ? at : -1;
                }
                default -> {
                    // An area segment: the role may follow it.
                }
            }
        }
        return -1;
    }

    /** A prefix matches that package and every package under it. */
    private static boolean matchesUtility(String pkg, List<String> prefixes) {
        for (String prefix : prefixes) {
            if (pkg.equals(prefix) || pkg.startsWith(prefix + ".")) {
                return true;
            }
        }
        return false;
    }
}
