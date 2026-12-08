import { Link } from 'react-router-dom';
import { Home, AlertTriangle } from 'lucide-react';

export default function NotFoundPage() {
  return (
    <div className="mx-auto mt-16 max-w-lg text-center">
      <div className="panel p-8">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-amber-500/15 text-amber-400">
          <AlertTriangle className="h-6 w-6" />
        </div>
        <p className="text-xs font-semibold uppercase tracking-widest text-volt">Error 404</p>
        <h1 className="mt-2 text-2xl font-bold text-white">Page not found</h1>
        <p className="mt-2 text-sm text-slate-400">
          The LeagueLine page you requested doesn&apos;t exist or may have been moved.
        </p>
        <div className="mt-6 flex justify-center">
          <Link to="/" className="btn-primary">
            <Home className="h-4 w-4" />
            Back to Public Hub
          </Link>
        </div>
      </div>
    </div>
  );
}