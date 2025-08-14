job "api-gateway-service" {

  datacenters = ["dc1"]

  type        = "service"

  group "api-gateway" {
    count = 1

    network {
      port "http" {}
    }

    task "api-gateway-app" {
      driver = "raw_exec"

      config {
        command = "/usr/bin/java"
        args = [
          "-Xms256m",
          "-Xmx512m",
          "-jar",
          "/opt/sivaramanr/api-gateway.jar",
          "--server.port=${NOMAD_PORT_http}"
        ]
      }

      env {
        SPRING_PROFILES_ACTIVE = "local"
      }

      resources {
        cpu    = 500
        memory = 512
        network {
          mbits = 10
        }
      }

      service {
        name = "api-gateway"
        port = "http"

        check {
          type     = "http"
          path     = "/actuator/health"
          interval = "10s"
          timeout  = "2s"
        }
      }
    }
  }
}
