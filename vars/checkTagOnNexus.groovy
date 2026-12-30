def call(String serviceName, String version, String nexusUrl, String registryPath, String credentialId = 'Nexus_Credentials') {
    def tagExists = false

    // Şifre `curl -u` ile argv'ye yazılmıyor (ps aux'ta görünürdü); curl ayarı stdin'den okuyor.
    // Anonim erişimde stdin boş kalır.
    def curlAuth = credentialId?.trim()
        ? '''printf '%s:%s' "$NEXUS_USER" "$NEXUS_PASS" | sed -e 's/[\\\\"]/\\\\&/g' -e 's/.*/user = "&"/' '''
        : 'true'

    def checkScript = """
        { set +x; } 2>/dev/null
        RESULT=\$(${curlAuth} | curl -sf -K - \
            "${nexusUrl}/service/rest/v1/search?repository=${registryPath}&name=${serviceName}&version=${version}" 2>/dev/null)
        echo "\$RESULT" | grep -q '"version"'
    """

    if (credentialId?.trim()) {
        withCredentials([usernamePassword(
            credentialsId: credentialId,
            usernameVariable: 'NEXUS_USER',
            passwordVariable: 'NEXUS_PASS'
        )]) {
            tagExists = sh(script: checkScript, returnStatus: true) == 0
        }
    } else {
        tagExists = sh(script: checkScript, returnStatus: true) == 0
    }

    return tagExists
}
