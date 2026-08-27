output "ec2_public_ip" {
  description = "Elastic public IP address assigned to the EC2 Docker Compose host."
  value       = aws_eip.compose_host.public_ip
}

output "ec2_public_dns" {
  description = "Public DNS name of the EC2 Docker Compose host."
  value       = aws_eip.compose_host.public_dns
}

output "ssh_command" {
  description = "SSH command for the EC2 Docker Compose host."
  value       = "ssh ubuntu@${aws_eip.compose_host.public_ip}"
}

output "app_url" {
  description = "Public application gateway URL."
  value       = "http://${aws_eip.compose_host.public_ip}:8080"
}

output "health_url" {
  description = "Public gateway health check URL."
  value       = "http://${aws_eip.compose_host.public_ip}:8080/health"
}

output "public_auth_issuer_uri" {
  description = "Public Keycloak issuer URI to use as JWT_ISSUER_URI for the EC2 Docker Compose deployment."
  value       = "http://${aws_eip.compose_host.public_ip}:8080/auth/realms/mini-omnichannel"
}

output "public_auth_token_url" {
  description = "Public Keycloak token endpoint URL exposed through the EC2 application gateway."
  value       = "http://${aws_eip.compose_host.public_ip}:8080/auth/realms/mini-omnichannel/protocol/openid-connect/token"
}

output "compose_env" {
  description = "Environment values to write to the EC2 deployment .env file before restarting Docker Compose."
  value       = <<-EOT
    JWT_ISSUER_URI=http://${aws_eip.compose_host.public_ip}:8080/auth/realms/mini-omnichannel
    JWT_TOKEN_URL=/auth/realms/mini-omnichannel/protocol/openid-connect/token
  EOT
}

output "deploy_path" {
  description = "Deployment directory prepared on the EC2 instance."
  value       = var.deploy_path
}
