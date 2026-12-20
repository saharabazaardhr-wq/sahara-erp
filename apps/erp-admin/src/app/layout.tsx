import './globals.css';
import Shell from '@/components/Shell';

export const metadata = {
  title: 'Sahara Bazaar ERP',
  description: 'Enterprise Retail Management System — Admin',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <Shell>{children}</Shell>
      </body>
    </html>
  );
}
