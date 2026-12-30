@Library('devops-jenkins-library') _

pipeline {
    agent { label "linux" }

    parameters {
        choice(name: 'ENVIRONMENT', choices: ['test', 'preprod', 'prod'], description: 'Deploy ortamını seçin')
        booleanParam(name: 'FORCE_REBUILD', defaultValue: false, description: 'Tüm imajları zorla yeniden build et')
        booleanParam(name: 'USE_EXISTING_IMAGE', defaultValue: false, description: 'Tag mevcutsa diff olsa bile build/push atla, mevcut imajı kullan')
        string(name: 'VERSION_TAG', defaultValue: 'test-v1.0', description: 'Deploy edilecek imaj tag (örn: test-v1.0)')
    }

    options { timeout(time: 19999, unit: 'SECONDS') }

    stages {
        // Stage gövdeleri kütüphanede (vars/*Stage.groovy): mantık değişikliği Jenkinsfile'lara
        // dokunmadan dağılır. initializeStage, VERSION / APP / GLOBAL_TARGETS gibi env'leri yazar.
        stage('Initialize') { steps { initializeStage() } }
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
        // E-posta alıcıları: adres ya da vars/emailTeams.groovy'deki takım adı, virgülle birden fazla
        always  { sendEmailNotification(recipientEmail: 'Takim_1, Takim_2') }
        cleanup { cleanWs(deleteDirs: true, disableDeferredWipeout: true, notFailBuild: true) }
    }
}
