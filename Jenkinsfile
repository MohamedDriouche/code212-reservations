pipeline {
    agent any
    options { skipDefaultCheckout(); timestamps() }
    parameters {
        choice(name: 'JDK_MODE', choices: ['parallel', 'sequential'], description: 'Comparer la durée')
        string(name: 'MAVEN_JDK17', defaultValue: 'maven:3.9.9-eclipse-temurin-17', description: 'Image autorisée labo')
        string(name: 'MAVEN_JDK21', defaultValue: 'maven:3.9.9-eclipse-temurin-21', description: 'Image autorisée labo')
        string(name: 'SMOKE_PORT', defaultValue: '18080', description: 'Port local libre attribué')
        string(name: 'SONAR_SERVER', defaultValue: 'SonarQube', description: 'Nom déclaré dans Jenkins')
        string(name: 'SONAR_SCANNER_VERSION', defaultValue: '5.0.0.4389', description: 'Adapter à la version validée au labo')
        string(name: 'SONAR_PROJECT_KEY', defaultValue: 'code212-reservations', description: 'Projet SonarQube')
    }
    stages {
        stage('Checkout') {
            steps { checkout scm; sh 'git rev-parse HEAD | tee revision.txt'; stash name: 'sources', includes: '**/*', excludes: 'target/**,.git/**' }
        }
        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
                recordCoverage tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']]
            }
            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
        }
        stage('Analyse SonarQube') {
            steps {
                withSonarQubeEnv(params.SONAR_SERVER) {
                    sh 'test -f target/site/jacoco/jacoco.xml && mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:$SONAR_SCANNER_VERSION:sonar -Dsonar.projectKey="$SONAR_PROJECT_KEY" -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml'
                }
            }
        }
        stage('Quality Gate') {
            steps { timeout(time: 10, unit: 'MINUTES') { waitForQualityGate abortPipeline: true } }
        }
        stage('Matrice JDK') {
            steps {
                script {
                    def jobs = [
                        'JDK 17': { matrixBuild('17', params.MAVEN_JDK17) },
                        'JDK 21': { matrixBuild('21', params.MAVEN_JDK21) }
                    ]
                    def started = System.currentTimeMillis()
                    if (params.JDK_MODE == 'parallel') { parallel jobs }
                    else { jobs.each { name, run -> run() } }
                    echo "Matrice ${params.JDK_MODE}: ${System.currentTimeMillis()-started} ms"
                }
            }
        }
        stage('Artifact validé') {
            steps {
                sh 'cp target/reservations-1.0.0.jar .; sha256sum reservations-1.0.0.jar | tee artifact.sha256'
                archiveArtifacts artifacts: 'reservations-1.0.0.jar,artifact.sha256,revision.txt', fingerprint: true
                stash name: 'validated-jar', includes: 'reservations-1.0.0.jar,artifact.sha256,scripts/smoke-jar.sh'
            }
        }
        stage('Approbation main') {
            when { beforeInput true; branch 'main' }
            options { timeout(time: 10, unit: 'MINUTES') }
            input { message 'Promouvoir le JAR validé ?'; ok 'Approuver' }
            steps { echo 'Promotion autorisée' }
        }
        stage('Recette du JAR') {
            when { branch 'main' }
            steps {
                dir('promotion') {
                    deleteDir()
                    unstash 'validated-jar'
                    sh 'bash scripts/smoke-jar.sh "$SMOKE_PORT"'
                }
            }
            post { always { archiveArtifacts artifacts: 'promotion/smoke.log,promotion/health.txt', allowEmptyArchive: true } }
        }
    }
}

def matrixBuild(String jdk, String image) {
    stage("Tests JDK ${jdk}") {
        dir("matrix-jdk-${jdk}") {
            deleteDir()
            unstash 'sources'
            try {
                docker.image(image).inside {
                    sh 'cat revision.txt; java -version; mvn -version; mvn -B clean verify'
                }
            } finally {
                junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: false
            }
        }
    }
}
