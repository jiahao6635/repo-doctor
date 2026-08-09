package io.github.jiahao6635.repodoctor.rules;

import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.RepositoryContext;
import io.github.jiahao6635.repodoctor.core.Rule;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JdkMinimumVersionRule implements Rule {
    public static final String ID = "jdk.minimum-version";

    private static final Pattern JAVA_VERSION_FILE = Pattern.compile(
            "(?i)^(?:[a-z][a-z0-9._-]*[-_])?(?:1\\.)?(\\d{1,3})(?:\\.\\d+)*(?:[-+].*)?$"
    );
    private static final Pattern SIMPLE_JAVA_VERSION = Pattern.compile(
            "^(?:1\\.)?(\\d{1,3})(?:\\.\\d+)*(?:[-+].*)?$"
    );
    private static final Pattern PROPERTY_REFERENCE = Pattern.compile("^\\$\\{([^}]+)}$");
    private static final Pattern GRADLE_LANGUAGE_VERSION = Pattern.compile(
            "JavaLanguageVersion\\s*\\.\\s*of\\s*\\(\\s*[\"']?(\\d{1,3})[\"']?\\s*\\)"
    );
    private static final Pattern GRADLE_JVM_TOOLCHAIN = Pattern.compile(
            "jvmToolchain\\s*\\(\\s*(\\d{1,3})\\s*\\)"
    );

    private final IntSupplier runtimeFeature;

    public JdkMinimumVersionRule() {
        this(() -> Runtime.version().feature());
    }

    public JdkMinimumVersionRule(IntSupplier runtimeFeature) {
        this.runtimeFeature = java.util.Objects.requireNonNull(runtimeFeature, "runtimeFeature");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public List<Finding> evaluate(RepositoryContext repository) throws Exception {
        boolean applicable = repository.isRegularFile(".java-version")
                || repository.isRegularFile("pom.xml")
                || repository.isRegularFile("build.gradle")
                || repository.isRegularFile("build.gradle.kts");

        if (!applicable) {
            return List.of(new Finding(
                    ID,
                    "Minimum JDK version",
                    Status.SKIP,
                    Severity.INFO,
                    "No supported Java build descriptor was found.",
                    List.of(),
                    null
            ));
        }

        List<VersionDeclaration> declarations = new ArrayList<>();
        List<Evidence> invalidDeclarations = new ArrayList<>();
        inspectJavaVersionFile(repository, declarations, invalidDeclarations);
        inspectPom(repository, declarations, invalidDeclarations);
        inspectGradle(repository, "build.gradle", declarations);
        inspectGradle(repository, "build.gradle.kts", declarations);

        if (declarations.isEmpty()) {
            List<Evidence> evidence = invalidDeclarations.isEmpty()
                    ? existingBuildDescriptors(repository)
                    : invalidDeclarations;
            return List.of(new Finding(
                    ID,
                    "Minimum JDK version",
                    Status.WARN,
                    Severity.MEDIUM,
                    "No supported minimum JDK version declaration was detected.",
                    evidence,
                    Remediation.of(
                            "Declare one JDK major version in .java-version and the build toolchain."
                    )
            ));
        }

        Set<Integer> versions = new TreeSet<>();
        List<Evidence> evidence = new ArrayList<>();
        for (VersionDeclaration declaration : declarations) {
            versions.add(declaration.major());
            evidence.add(new Evidence(
                    declaration.source(),
                    declaration.line(),
                    declaration.label() + " declares JDK " + declaration.major()
            ));
        }
        evidence.addAll(invalidDeclarations);

        if (versions.size() > 1) {
            int effectiveMinimum = versions.stream().mapToInt(Integer::intValue).max().orElseThrow();
            return List.of(new Finding(
                    ID,
                    "Minimum JDK version",
                    Status.FAIL,
                    Severity.HIGH,
                    "Conflicting JDK declarations were found: " + versions
                            + ". The highest declared requirement is JDK " + effectiveMinimum + ".",
                    evidence,
                    Remediation.of(
                            "Align .java-version, Maven compiler settings, and Gradle toolchains to one JDK major version."
                    )
            ));
        }

        int version = versions.iterator().next();
        int runtime = runtimeFeature.getAsInt();
        evidence.add(Evidence.of("runtime", "Repo Doctor is running on JDK " + runtime + "."));

        if (runtime < version) {
            return List.of(new Finding(
                    ID,
                    "Minimum JDK version",
                    Status.FAIL,
                    Severity.HIGH,
                    "Current runtime JDK " + runtime
                            + " does not satisfy the repository minimum JDK " + version + ".",
                    evidence,
                    Remediation.of(
                            "Run Repo Doctor and the repository build with JDK " + version + " or newer."
                    )
            ));
        }

        if (!invalidDeclarations.isEmpty()) {
            return List.of(new Finding(
                    ID,
                    "Minimum JDK version",
                    Status.WARN,
                    Severity.MEDIUM,
                    "JDK " + version + " was detected, but another version declaration could not be interpreted.",
                    evidence,
                    Remediation.of("Replace unsupported or malformed version declarations with a numeric JDK major version.")
            ));
        }

        return List.of(new Finding(
                ID,
                "Minimum JDK version",
                Status.PASS,
                Severity.INFO,
                "Current runtime JDK " + runtime
                        + " satisfies the repository minimum JDK " + version + ".",
                evidence,
                null
        ));
    }

    private void inspectJavaVersionFile(
            RepositoryContext repository,
            List<VersionDeclaration> declarations,
            List<Evidence> invalidDeclarations
    ) throws Exception {
        Optional<String> content = repository.readUtf8(".java-version");
        if (content.isEmpty()) {
            return;
        }
        String value = content.get().lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .findFirst()
                .orElse("");
        Optional<Integer> major = parseJavaVersionFile(value);
        if (major.isPresent()) {
            declarations.add(new VersionDeclaration(
                    major.get(),
                    ".java-version",
                    1,
                    ".java-version"
            ));
        } else {
            invalidDeclarations.add(Evidence.at(
                    ".java-version",
                    1,
                    "The version declaration is empty or unsupported."
            ));
        }
    }

    private void inspectPom(
            RepositoryContext repository,
            List<VersionDeclaration> declarations,
            List<Evidence> invalidDeclarations
    ) throws Exception {
        Optional<String> pomContent = repository.readUtf8("pom.xml");
        if (pomContent.isEmpty()) {
            return;
        }

        String xml = pomContent.get();
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        Element project = document.getDocumentElement();
        Map<String, String> properties = readProperties(project);
        Optional<MavenCandidate> candidate = selectMavenCandidate(project, properties);
        if (candidate.isEmpty()) {
            return;
        }

        MavenCandidate selected = candidate.get();
        String resolved = resolveProperty(selected.rawValue(), properties);
        Optional<Integer> major = parseSimpleVersion(resolved);
        int line = repository.lineOf(xml, selected.rawValue());
        if (major.isPresent()) {
            declarations.add(new VersionDeclaration(
                    major.get(),
                    "pom.xml",
                    line,
                    selected.label()
            ));
        } else {
            invalidDeclarations.add(Evidence.at(
                    "pom.xml",
                    line,
                    selected.label() + " uses an unsupported value."
            ));
        }
    }

    private void inspectGradle(
            RepositoryContext repository,
            String file,
            List<VersionDeclaration> declarations
    ) throws Exception {
        Optional<String> content = repository.readUtf8(file);
        if (content.isEmpty()) {
            return;
        }
        collectGradleMatches(
                repository,
                file,
                content.get(),
                GRADLE_LANGUAGE_VERSION,
                "Java toolchain languageVersion",
                declarations
        );
        collectGradleMatches(
                repository,
                file,
                content.get(),
                GRADLE_JVM_TOOLCHAIN,
                "Gradle jvmToolchain",
                declarations
        );
    }

    private void collectGradleMatches(
            RepositoryContext repository,
            String file,
            String content,
            Pattern pattern,
            String label,
            List<VersionDeclaration> declarations
    ) {
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            declarations.add(new VersionDeclaration(
                    Integer.parseInt(matcher.group(1)),
                    file,
                    repository.lineOf(content, matcher.group()),
                    label
            ));
        }
    }

    private Optional<MavenCandidate> selectMavenCandidate(
            Element project,
            Map<String, String> properties
    ) {
        Optional<String> pluginRelease = compilerPluginRelease(project);
        if (pluginRelease.isPresent()) {
            return Optional.of(new MavenCandidate("maven-compiler-plugin release", pluginRelease.get()));
        }
        if (properties.containsKey("maven.compiler.release")) {
            return Optional.of(new MavenCandidate(
                    "maven.compiler.release",
                    properties.get("maven.compiler.release")
            ));
        }
        if (properties.containsKey("java.version")) {
            return Optional.of(new MavenCandidate("java.version", properties.get("java.version")));
        }
        if (properties.containsKey("maven.compiler.source")) {
            return Optional.of(new MavenCandidate(
                    "maven.compiler.source",
                    properties.get("maven.compiler.source")
            ));
        }
        return Optional.empty();
    }

    private Optional<String> compilerPluginRelease(Element project) {
        NodeList plugins = project.getElementsByTagName("plugin");
        for (int i = 0; i < plugins.getLength(); i++) {
            Element plugin = (Element) plugins.item(i);
            Optional<Element> artifactId = directChild(plugin, "artifactId");
            if (artifactId.isEmpty()
                    || !"maven-compiler-plugin".equals(artifactId.get().getTextContent().trim())) {
                continue;
            }
            Optional<Element> configuration = directChild(plugin, "configuration");
            if (configuration.isEmpty()) {
                continue;
            }
            Optional<Element> release = directChild(configuration.get(), "release");
            if (release.isPresent()) {
                return Optional.of(release.get().getTextContent().trim());
            }
        }
        return Optional.empty();
    }

    private Map<String, String> readProperties(Element project) {
        Map<String, String> properties = new LinkedHashMap<>();
        Optional<Element> propertyContainer = directChild(project, "properties");
        if (propertyContainer.isEmpty()) {
            return properties;
        }
        NodeList children = propertyContainer.get().getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element element) {
                properties.put(nodeName(element), element.getTextContent().trim());
            }
        }
        return properties;
    }

    private Optional<Element> directChild(Element parent, String name) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element element && name.equals(nodeName(element))) {
                return Optional.of(element);
            }
        }
        return Optional.empty();
    }

    private String nodeName(Element element) {
        return element.getLocalName() == null ? element.getNodeName() : element.getLocalName();
    }

    private String resolveProperty(String rawValue, Map<String, String> properties) {
        String value = rawValue.trim();
        for (int i = 0; i < 5; i++) {
            Matcher matcher = PROPERTY_REFERENCE.matcher(value);
            if (!matcher.matches()) {
                return value;
            }
            String resolved = properties.get(matcher.group(1));
            if (resolved == null) {
                return value;
            }
            value = resolved.trim();
        }
        return value;
    }

    private Optional<Integer> parseJavaVersionFile(String value) {
        Matcher matcher = JAVA_VERSION_FILE.matcher(value.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Optional.of(Integer.parseInt(matcher.group(1)));
    }

    private Optional<Integer> parseSimpleVersion(String value) {
        Matcher matcher = SIMPLE_JAVA_VERSION.matcher(value.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Optional.of(Integer.parseInt(matcher.group(1)));
    }

    private List<Evidence> existingBuildDescriptors(RepositoryContext repository) {
        List<Evidence> evidence = new ArrayList<>();
        for (String file : List.of(".java-version", "pom.xml", "build.gradle", "build.gradle.kts")) {
            if (repository.isRegularFile(file)) {
                evidence.add(Evidence.of(file, "No supported numeric JDK declaration was found here."));
            }
        }
        return evidence;
    }

    private record VersionDeclaration(int major, String source, Integer line, String label) {
    }

    private record MavenCandidate(String label, String rawValue) {
    }
}
