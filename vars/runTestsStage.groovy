// 'Run Tests' stage'inin govdesi: test_command tanimli servislerin imajini ilk deploy
// hedefinde container icinde calistirir:
//   stage('Run Tests') { steps { runTestsStage() } }
//
// PULL_EXISTING=1'de de kosulur: yoksa testi dusen imaj, kod degismeden tekrar
// calistirmada test edilmeden deploy oluyordu.
def call(Map config = [:]) {
    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    def servicesConfig = readYaml file: servicesFile
    // Öncelik deployAllServices ile aynı: DEPLOY_TARGETS → GLOBAL_TARGETS → IP1..IP4
    def targets = env.DEPLOY_TARGETS?.trim() ?: env.GLOBAL_TARGETS?.trim()
    def targetList = targets
        ? targets.split(',').collect { it.trim() }.findAll { it }
        : [env.IP1, env.IP2, env.IP3, env.IP4].findAll { it?.trim() }
    def testTarget = targetList ? targetList[0] : null
    def useExisting = env.PULL_EXISTING == '1'
    servicesConfig.services.each { svc ->
        def key = svc.name?.trim()?.toUpperCase()
        def willTest = env."DO_${key}" == '1' || useExisting
        if (willTest && svc.test_command && testTarget) {
            runTestsInContainer([
                serviceName     : svc.image_name ?: svc.name,
                version         : env.VERSION,
                nexusUrl        : env.NEXUS_URL,
                nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
                registryPath    : env.REGISTRY_PATH,
                deployIp        : testTarget,
                testCommand     : svc.test_command,
                sshUser         : svc.ssh_user ?: env.GLOBAL_SSH_USER?.trim(),
                sshPort         : svc.ssh_port ?: env.GLOBAL_SSH_PORT?.trim()
            ])
        } else if (willTest && !testTarget) {
            echo "⏭️ [${svc.name}]: test hedef IP yok → test stage'i atlanıyor."
        } else if (willTest) {
            echo "⏭️ [${svc.name}]: test komutu tanımlı değil → test stage'i atlanıyor."
        } else {
            echo "⏭️ [${svc.name}]: build edilmedi → test stage'i atlanıyor."
        }
    }
}
