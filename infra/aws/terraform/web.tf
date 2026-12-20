# S3 + CloudFront for the two Next.js apps (static export), with ACM in us-east-1.

locals {
  web_sites = {
    admin  = var.admin_host
    portal = var.portal_host
  }
}

# ---- ACM certs (CloudFront requires us-east-1) ----
resource "aws_acm_certificate" "web" {
  for_each          = local.web_sites
  provider          = aws.us_east_1
  domain_name       = each.value
  validation_method = "DNS"
  lifecycle { create_before_destroy = true }
}

# ---- S3 origin buckets (private; served only through CloudFront) ----
resource "aws_s3_bucket" "web" {
  for_each = local.web_sites
  bucket   = "${var.project}-${each.key}-${data.aws_caller_identity.current.account_id}"
}

resource "aws_s3_bucket_public_access_block" "web" {
  for_each                = local.web_sites
  bucket                  = aws_s3_bucket.web[each.key].id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_cloudfront_origin_access_control" "web" {
  for_each                          = local.web_sites
  name                              = "${var.project}-${each.key}-oac"
  origin_access_control_origin_type = "s3"
  signing_behavior                  = "always"
  signing_protocol                  = "sigv4"
}

resource "aws_cloudfront_distribution" "web" {
  for_each            = local.web_sites
  enabled             = true
  default_root_object = "index.html"
  aliases             = [each.value]

  origin {
    domain_name              = aws_s3_bucket.web[each.key].bucket_regional_domain_name
    origin_id                = "s3-${each.key}"
    origin_access_control_id = aws_cloudfront_origin_access_control.web[each.key].id
  }

  default_cache_behavior {
    allowed_methods        = ["GET", "HEAD", "OPTIONS"]
    cached_methods         = ["GET", "HEAD"]
    target_origin_id       = "s3-${each.key}"
    viewer_protocol_policy = "redirect-to-https"
    compress               = true
    forwarded_values {
      query_string = false
      cookies { forward = "none" }
    }
    min_ttl     = 0
    default_ttl = 3600
    max_ttl     = 86400
  }

  # SPA fallback so client-side routes resolve
  custom_error_response {
    error_code         = 403
    response_code      = 200
    response_page_path = "/index.html"
  }
  custom_error_response {
    error_code         = 404
    response_code      = 200
    response_page_path = "/index.html"
  }

  restrictions {
    geo_restriction { restriction_type = "none" }
  }

  viewer_certificate {
    acm_certificate_arn      = aws_acm_certificate.web[each.key].arn
    ssl_support_method       = "sni-only"
    minimum_protocol_version = "TLSv1.2_2021"
  }
}

# Bucket policy: allow only this CloudFront distribution to read
data "aws_iam_policy_document" "web" {
  for_each = local.web_sites
  statement {
    actions   = ["s3:GetObject"]
    resources = ["${aws_s3_bucket.web[each.key].arn}/*"]
    principals {
      type        = "Service"
      identifiers = ["cloudfront.amazonaws.com"]
    }
    condition {
      test     = "StringEquals"
      variable = "AWS:SourceArn"
      values   = [aws_cloudfront_distribution.web[each.key].arn]
    }
  }
}

resource "aws_s3_bucket_policy" "web" {
  for_each = local.web_sites
  bucket   = aws_s3_bucket.web[each.key].id
  policy   = data.aws_iam_policy_document.web[each.key].json
}
