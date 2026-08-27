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
  value       = "http://${aws_eip.compose_host.public_ip}:8083"
}

output "health_url" {
  description = "Public gateway health check URL."
  value       = "http://${aws_eip.compose_host.public_ip}:8083/health"
}

output "deploy_path" {
  description = "Deployment directory prepared on the EC2 instance."
  value       = var.deploy_path
}
