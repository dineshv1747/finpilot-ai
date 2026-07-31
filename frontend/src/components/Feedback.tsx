import React from 'react';
import { Loader2 } from 'lucide-react';

export const Spinner: React.FC<{ className?: string }> = ({ className = '' }) => (
    <Loader2 className={`animate-spin text-blue-500 ${className}`} />
);

interface EmptyStateProps {
    icon: React.ReactNode;
    title: string;
    description?: string;
}

export const EmptyState: React.FC<EmptyStateProps> = ({ icon, title, description }) => (
    <div className="flex flex-col items-center justify-center py-12 text-center text-slate-500">
        <div className="mb-3 opacity-40">{icon}</div>
        <p className="text-sm font-medium text-slate-400">{title}</p>
        {description && <p className="text-xs mt-1 text-slate-600">{description}</p>}
    </div>
);
