pipeline {
    agent any
    options { skipDefaultCheckout(); timestamps() }
    parameters {
        string(name: 'SONAR_SERVER', defaultValue: 'SonarQube', description: 'Nom déclaré dans Jenkins')
        string(name: 'SONAR_SCANNER_VERSION', defaultValue: '5.0.0.4389', description: 'Adapter à la version validée au labo')
        string(name: 'SONAR_PROJECT_KEY', defaultValue: 'code212-reservations', description: 'Projet SonarQube')
    }
    stages {
        stage('Checkout') {
            steps { checkout scm; sh 'git rev-parse HEAD' }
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
        stage('Livraison démo') { steps { echo 'Quality Gate accepté' } }
    }
}
