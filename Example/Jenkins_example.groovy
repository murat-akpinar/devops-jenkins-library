@Library('devops-jenkins-library') _

pipeline {
    agent { label "linux" }

    parameters {
        choice(name: 'ENVIRONMENT', choices: ['test', 'preprod', 'prod'], description: 'Deploy ortamını seçin')
        booleanParam(name: 'FORCE_REBUILD', defaultValue: false, description: 'Tüm imajları zorla yeniden build et')
        booleanParam(name: 'USE_EXISTING_IMAGE', defaultValue: false, description: 'Tag mevcutsa diff olsa bile build/push atla, mevcut imajı kullan')
        string(name: 'VERSION_TAG', defaultValue: 'test-v1.0', description: 'Deploy edilecek imaj tag (örn: test-v1.0)')
    }

    // VERSION bilerek environment{} içinde TANIMLANMIYOR: orada tanımlanan değer pipeline içinden
    // env.VERSION = ... ile ezilemiyor. Sürüm aşağıda, Initialize aşamasında set ediliyor.

    options { timeout(time: 19999, unit: 'SECONDS') }

    stages {
        stage('Initialize') {
            steps {
                script {
                    env.VERSION = (params.VERSION_TAG ?: '').trim() ?: 'test-v1.0'
                    // Build History'de "#42 test-v1.0" görünsün. error() kontrollerinden ÖNCE çağrılmalı.
                    buildLabel()
                    def CFG = globalConfig()
                    env.NEXUS_URL            = CFG.NEXUS_URL
                    env.NEXUS_REGISTRY_URL   = CFG.NEXUS_REGISTRY_URL ?: CFG.NEXUS_URL
                    env.REGISTRY_PATH        = CFG.REGISTRY_PATH
                    env.SONAR_SERVER         = CFG.SONAR_SERVER
                    env.NEXUS_CREDENTIAL_ID  = CFG.NEXUS_CREDENTIAL_ID  ?: 'Nexus_Credentials'
                    env.HARBOR_CREDENTIAL_ID = CFG.HARBOR_CREDENTIAL_ID ?: ''
                    // Harbor registry adresini parçalardan hesapla: HOST/PROJECT
                    def harborHost = CFG.HARBOR_URL?.trim() ? CFG.HARBOR_URL.replaceAll('^https?://', '') : ''
                    def harborPath = CFG.HARBOR_REGISTRY_PATH?.trim() ?: ''
                    env.HARBOR_REGISTRY = (harborHost && harborPath) ? "${harborHost}/${harborPath}" : ''
                    if (!fileExists('services.yml')) {
                        error "❌ services.yml dosyası bulunamadı!"
                    }
                    def servicesConfig = readYaml file: 'services.yml'
                    env.APP            = servicesConfig.app_name ?: error("❌ services.yml içinde 'app_name' tanımlı değil!")
                    env.RECIPIENT_EMAIL = servicesConfig.recipients ?: ''
                    def envConfig = servicesConfig.environments?."${params.ENVIRONMENT}"
                    if (!envConfig) error "❌ '${params.ENVIRONMENT}' ortamı services.yml içinde tanımlı değil!"
                    env.GLOBAL_TARGETS = envConfig.deploy_targets
                        ? envConfig.deploy_targets.collect { it.toString().trim() }.join(',')
                        : ''
                    // SSH kullanıcısı ve portu services.yml'de environments.<ortam> altında
                    // tanımlanır. Burada VARSAYILAN TUTULMAZ: aynı varsayılanın hem burada hem
                    // kütüphanede yaşaması, birini değiştirince diğerinin sessizce geride
                    // kalması demek. Tanımlı değilse boş bırakılır ve kütüphanenin kendi
                    // varsayılanı devreye girer.
                    env.GLOBAL_SSH_PORT = envConfig.ssh_port?.toString() ?: ''
                    env.GLOBAL_SSH_USER = envConfig.ssh_user?.toString() ?: ''
                    echo "ℹ️ Kullanılacak VERSION: ${env.VERSION}"
                    echo "ℹ️ Ortam: ${params.ENVIRONMENT}"
                    echo "ℹ️ APP: ${env.APP}"
                    echo "ℹ️ Deploy hedefleri: ${env.GLOBAL_TARGETS}"
                    echo "✅ services.yml dosyası okundu"
                }
            }
        }

        // Stage gövdeleri kütüphanede (vars/tagCheckStage, diffCheckStage, buildAndPushStage,
        // runTestsStage): biçim/mantık değişikliği Jenkinsfile'lara dokunmadan dağılır.
        stage('Tag Check on Nexus') { steps { tagCheckStage() } }
        stage('Diff Check')         { steps { diffCheckStage() } }

        // Sonar bilerek Diff Check'ten SONRA: değişiklik yoksa (PULL_EXISTING=1) analiz ve
        // gate atlanır, gate yine de Build & Push'tan önce olduğu için build'i bloklar.
        stage('SonarQube Analysis') { steps { sonarQubeAnalysis(env.SONAR_SERVER) } }
        stage('SonarQube Quality Gate') { steps { sonarQubeQualityGate() } }

        stage('Build & Push Services') { steps { buildAndPushStage() } }

        stage('Checkov IaC Scan')        { steps { checkovScan(env.VERSION) } }
        stage('Checkov Quality Gate')    { steps { checkovQualityGate(env.APP, 'C') } }
        stage('OSV-Scanner Scan')        { steps { osvScan(env.VERSION) } }
        stage('OSV Quality Gate')        { steps { osvQualityGate(env.APP, 'C') } }
        stage('DockerScan Scan')         { steps { trivyScan(env.VERSION) } }
        stage('DockerScan Quality Gate') { steps { trivyQualityGate(env.APP, 'C') } }

        // dockerCleanup(): sadece dangling imaj + build cache temizler, env.VERSION dışındaki
        // eski tag'leri services.yml'e bakarak siler. `docker system prune -af` deploy aşamasının
        // henüz çekmediği imajları da sildiği için artık kullanılmıyor.
        stage('Docker Cleanup') { steps { dockerCleanup() } }

        stage('Run Tests') { steps { runTestsStage() } }

        // deployAllServices(): imajları tüm hedeflere önden çeker, sonra yalnızca değişen
        // servisleri deploy eder ve `docker compose up`ı her host'ta tam olarak bir kez çalıştırır.
        // Aşağıdaki tek çağrı, eskiden bu stage'de elle yazılan pull + deploy döngüsünün yerini alır.
        stage('Deploy') {
            steps {
                script {
                    echo "Deploy Edilecek Uygulama: ${env.APP}:${env.VERSION}"
                    deployAllServices([
                        appName         : env.APP,
                        version         : env.VERSION,
                        nexusUrl        : env.NEXUS_URL,
                        nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
                        registryPath    : env.REGISTRY_PATH,
                        credentialsMap  : collectCredentials(),
                        pruneImages     : true    // bu build'de deploy edilen imajların eski sürüm tag'lerini siler (varsayılan)
                    ])
                }
            }
        }
    }

    post {
        success {
            script {
                sendEmailNotification([
                    status        : 'success',
                    appName       : env.APP,
                    recipientEmail: env.RECIPIENT_EMAIL,
                    nexusUrl      : env.NEXUS_URL
                ])
            }
        }
        failure {
            script {
                sendEmailNotification([
                    status        : 'failure',
                    appName       : env.APP,
                    recipientEmail: env.RECIPIENT_EMAIL,
                    nexusUrl      : env.NEXUS_URL
                ])
            }
        }
        aborted {
            script {
                sendEmailNotification([
                    status        : 'aborted',
                    appName       : env.APP,
                    recipientEmail: env.RECIPIENT_EMAIL,
                    nexusUrl      : env.NEXUS_URL
                ])
            }
        }
        always {
            cleanWs(deleteDirs: true, disableDeferredWipeout: true, notFailBuild: true)
        }
    }
}
