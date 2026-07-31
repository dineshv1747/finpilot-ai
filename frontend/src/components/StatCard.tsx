import React from 'react';

interface StatCardProps {
    label: string;
    value: string;
    sub?: string;
    icon: React.ReactNode;
    accent?: string; // tailwind color class e.g. 'blue' | 'violet' | 'emerald' | 'rose'
}

const ACCENT_MAP: Record<string, string> = {
    blue: 'from-blue-500/20 to-blue-600/5 border-blue-500/20 text-blue-400',
    violet: 'from-violet-500/20 to-violet-600/5 border-violet-500/20 text-violet-400',
    emerald: 'from-emerald-500/20 to-emerald-600/5 border-emerald-500/20 text-emerald-400',
    rose: 'from-rose-500/20 to-rose-600/5 border-rose-500/20 text-rose-400',
};

export const StatCard: React.FC<StatCardProps> = ({ label, value, sub, icon, accent = 'blue' }) => {
    const cls = ACCENT_MAP[accent] ?? ACCENT_MAP.blue;
    return (
        <div className={`relative overflow-hidden rounded-2xl border bg-gradient-to-br p-5 ${cls} backdrop-blur-sm`}>
            <div className="flex items-start justify-between">
                <div>
                    <p className="text-xs font-medium text-slate-400 uppercase tracking-wider mb-1">{label}</p>
                    <p className="text-2xl font-bold text-white">{value}</p>
                    {sub && <p className="text-xs text-slate-500 mt-0.5">{sub}</p>}
                </div>
                <div className="opacity-80">{icon}</div>
            </div>
        </div>
    );
};
