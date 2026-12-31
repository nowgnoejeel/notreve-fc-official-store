import type { NextConfig } from 'next';

const apiUrl = process.env.API_URL ?? 'http://localhost:8080';

const nextConfig: NextConfig = {
  transpilePackages: ['@notrevefc/api-client'],
  // 브라우저가 주소 하나만 쓰도록 백엔드로 중계한다. 값은 빌드할 때 고정된다.
  async rewrites() {
    return [
      { source: '/api/:path*', destination: `${apiUrl}/api/:path*` },
      { source: '/images/:path*', destination: `${apiUrl}/images/:path*` },
    ];
  },
};

export default nextConfig;
