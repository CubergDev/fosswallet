// Rewrites Maven Central to Google's GCS mirror (Maven Central returns HTTP 429 from this sandbox)
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"
fun RepositoryHandler.fix() = all {
    if (this is MavenArtifactRepository && url.toString().contains("repo.maven.apache.org")) {
        setUrl(mirror)
    }
}
beforeSettings {
    pluginManagement.repositories.fix()
    dependencyResolutionManagement.repositories.fix()
    pluginManagement.repositories.maven { setUrl(mirror) }
}
