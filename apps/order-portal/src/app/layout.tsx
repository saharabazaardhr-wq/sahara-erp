import './globals.css';
import Link from 'next/link';

export const metadata = {
  title: 'Sahara Bazaar — Order Portal',
  description: 'Browse and order from Sahara Bazaar',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <header className="top">
          <h1>Sahara Bazaar — Order Portal</h1>
          <nav>
            <Link href="/">Catalogue</Link>
            <Link href="/cart">Cart</Link>
          </nav>
        </header>
        <div className="wrap">{children}</div>
      </body>
    </html>
  );
}
