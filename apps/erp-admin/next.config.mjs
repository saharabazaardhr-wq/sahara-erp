/** @type {import('next').NextConfig} */
// Dev: Node server with a rewrite proxy to the backend.
// Prod (STATIC_EXPORT=1): static export for S3 + CloudFront; the app then calls
// the backend by absolute URL via NEXT_PUBLIC_ERP_API_URL. Rewrites are not used
// in export mode, so they are only declared when not exporting.
const isExport = process.env.STATIC_EXPORT === '1';

const nextConfig = {
  reactStrictMode: true,
  ...(isExport
    ? { output: 'export', images: { unoptimized: true }, trailingSlash: true }
    : {
        async rewrites() {
          return [
            {
              source: '/api/v1/:path*',
              destination: `${process.env.ERP_API_URL || 'http://localhost:8080'}/api/v1/:path*`,
            },
          ];
        },
      }),
};
export default nextConfig;
