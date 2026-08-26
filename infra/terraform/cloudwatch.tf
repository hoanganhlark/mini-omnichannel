resource "aws_cloudwatch_log_group" "eks_application" {
  name              = "/aws/containerinsights/${aws_eks_cluster.main.name}/application"
  retention_in_days = var.cloudwatch_application_log_retention_days

  tags = {
    Name = "${local.name_prefix}-application-logs"
  }
}

resource "aws_iam_role_policy_attachment" "eks_node_cloudwatch_agent" {
  policy_arn = "arn:aws:iam::aws:policy/CloudWatchAgentServerPolicy"
  role       = aws_iam_role.eks_node.name
}

resource "kubernetes_namespace" "amazon_cloudwatch" {
  metadata {
    name = "amazon-cloudwatch"
  }

  depends_on = [aws_eks_node_group.main]
}

resource "kubernetes_service_account" "fluent_bit" {
  metadata {
    name      = "fluent-bit"
    namespace = kubernetes_namespace.amazon_cloudwatch.metadata[0].name
  }
}

resource "kubernetes_cluster_role" "fluent_bit" {
  metadata {
    name = "${local.name_prefix}-fluent-bit"
  }

  rule {
    api_groups = [""]
    resources  = ["namespaces", "pods", "pods/logs"]
    verbs      = ["get", "list", "watch"]
  }
}

resource "kubernetes_cluster_role_binding" "fluent_bit" {
  metadata {
    name = "${local.name_prefix}-fluent-bit"
  }

  role_ref {
    api_group = "rbac.authorization.k8s.io"
    kind      = "ClusterRole"
    name      = kubernetes_cluster_role.fluent_bit.metadata[0].name
  }

  subject {
    kind      = "ServiceAccount"
    name      = kubernetes_service_account.fluent_bit.metadata[0].name
    namespace = kubernetes_service_account.fluent_bit.metadata[0].namespace
  }
}

resource "kubernetes_config_map" "fluent_bit_cluster_info" {
  metadata {
    name      = "fluent-bit-cluster-info"
    namespace = kubernetes_namespace.amazon_cloudwatch.metadata[0].name
  }

  data = {
    "cluster.name" = aws_eks_cluster.main.name
    "http.port"    = "2020"
    "http.server"  = "On"
    "logs.region"  = var.aws_region
    "read.head"    = "Off"
    "read.tail"    = "On"
  }
}

resource "kubernetes_config_map" "fluent_bit_config" {
  metadata {
    name      = "fluent-bit-config"
    namespace = kubernetes_namespace.amazon_cloudwatch.metadata[0].name
  }

  data = {
    "fluent-bit.conf" = <<-EOT
      [SERVICE]
          Flush                     5
          Grace                     30
          Log_Level                 info
          Daemon                    off
          Parsers_File              parsers.conf
          HTTP_Server               $${HTTP_SERVER}
          HTTP_Listen               0.0.0.0
          HTTP_Port                 $${HTTP_PORT}

      @INCLUDE application-log.conf
    EOT

    "application-log.conf" = <<-EOT
      [INPUT]
          Name                      tail
          Tag                       application.*
          Path                      /var/log/containers/*_omnichannel_*.log
          Parser                    cri
          DB                        /var/fluent-bit/state/flb_container.db
          Mem_Buf_Limit             50MB
          Skip_Long_Lines           On
          Refresh_Interval          10
          Rotate_Wait               30
          storage.type              filesystem
          Read_From_Head            $${READ_FROM_HEAD}

      [FILTER]
          Name                      kubernetes
          Match                     application.*
          Kube_URL                  https://kubernetes.default.svc:443
          Kube_Tag_Prefix           application.var.log.containers.
          Merge_Log                 On
          Keep_Log                  Off
          K8S-Logging.Parser        On
          K8S-Logging.Exclude       Off

      [OUTPUT]
          Name                      cloudwatch_logs
          Match                     application.*
          region                    $${AWS_REGION}
          log_group_name            ${aws_cloudwatch_log_group.eks_application.name}
          log_stream_prefix         from-fluent-bit-
          auto_create_group         false
    EOT

    "parsers.conf" = <<-EOT
      [PARSER]
          Name                      cri
          Format                    regex
          Regex                     ^(?<time>[^ ]+) (?<stream>stdout|stderr) (?<logtag>[^ ]*) (?<log>.*)$
          Time_Key                  time
          Time_Format               %Y-%m-%dT%H:%M:%S.%L%z
    EOT
  }
}

resource "kubernetes_daemonset" "fluent_bit" {
  metadata {
    name      = "fluent-bit"
    namespace = kubernetes_namespace.amazon_cloudwatch.metadata[0].name
    labels = {
      "app.kubernetes.io/name" = "fluent-bit"
    }
  }

  spec {
    selector {
      match_labels = {
        "app.kubernetes.io/name" = "fluent-bit"
      }
    }

    template {
      metadata {
        labels = {
          "app.kubernetes.io/name" = "fluent-bit"
        }
      }

      spec {
        service_account_name             = kubernetes_service_account.fluent_bit.metadata[0].name
        termination_grace_period_seconds = 10

        container {
          name  = "fluent-bit"
          image = var.fluent_bit_image

          env {
            name = "AWS_REGION"
            value_from {
              config_map_key_ref {
                name = kubernetes_config_map.fluent_bit_cluster_info.metadata[0].name
                key  = "logs.region"
              }
            }
          }

          env {
            name = "CLUSTER_NAME"
            value_from {
              config_map_key_ref {
                name = kubernetes_config_map.fluent_bit_cluster_info.metadata[0].name
                key  = "cluster.name"
              }
            }
          }

          env {
            name = "HTTP_SERVER"
            value_from {
              config_map_key_ref {
                name = kubernetes_config_map.fluent_bit_cluster_info.metadata[0].name
                key  = "http.server"
              }
            }
          }

          env {
            name = "HTTP_PORT"
            value_from {
              config_map_key_ref {
                name = kubernetes_config_map.fluent_bit_cluster_info.metadata[0].name
                key  = "http.port"
              }
            }
          }

          env {
            name = "READ_FROM_HEAD"
            value_from {
              config_map_key_ref {
                name = kubernetes_config_map.fluent_bit_cluster_info.metadata[0].name
                key  = "read.head"
              }
            }
          }

          volume_mount {
            name       = "fluent-bit-state"
            mount_path = "/var/fluent-bit/state"
          }

          volume_mount {
            name       = "fluent-bit-config"
            mount_path = "/fluent-bit/etc/"
          }

          volume_mount {
            name       = "varlog"
            mount_path = "/var/log"
            read_only  = true
          }

          volume_mount {
            name       = "varlibdockercontainers"
            mount_path = "/var/lib/docker/containers"
            read_only  = true
          }

          resources {
            limits = {
              memory = "200Mi"
            }
            requests = {
              cpu    = "50m"
              memory = "100Mi"
            }
          }
        }

        volume {
          name = "fluent-bit-state"
          host_path {
            path = "/var/fluent-bit/state"
            type = "DirectoryOrCreate"
          }
        }

        volume {
          name = "fluent-bit-config"
          config_map {
            name = kubernetes_config_map.fluent_bit_config.metadata[0].name
          }
        }

        volume {
          name = "varlog"
          host_path {
            path = "/var/log"
          }
        }

        volume {
          name = "varlibdockercontainers"
          host_path {
            path = "/var/lib/docker/containers"
          }
        }
      }
    }
  }

  depends_on = [
    aws_cloudwatch_log_group.eks_application,
    aws_iam_role_policy_attachment.eks_node_cloudwatch_agent,
    kubernetes_cluster_role_binding.fluent_bit
  ]
}
