import React, { useState, useCallback } from 'react';
import { NavLink } from 'react-router-dom';
import { LayoutDashboard, MessageSquare, LogOut, Wallet, Menu, X } from 'lucide-react';
import { useAuth } from '../store/auth';

const NAV = [
    { to: '/', icon: LayoutDashboard, label: 'Dashboard' },
    { to: '/chat', icon: MessageSquare, label: 'AI Chat' },
];

export const Sidebar: React.FC = () => {
    const { user, logout } = useAuth();
    const [mobileOpen, setMobileOpen] = useState(false);

    const close = useCallback(() => setMobileOpen(false), []);

    const navContent = (
        <>
            {/* Logo */}
            <div className="flex items-center gap-2.5 mb-10 px-2">
                <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-blue-500 to-violet-600 flex items-center justify-center shadow-lg shadow-blue-500/30">
                    <Wallet size={16} className="text-white" />
                </div>
                <span className="text-white font-bold text-lg tracking-tight">FinPilot</span>
            </div>

            {/* Nav */}
            <nav className="flex flex-col gap-1 flex-1">
                {NAV.map(({ to, icon: Icon, label }) => (
                    <NavLink
                        key={to}
                        to={to}
                        end={to === '/'}
                        onClick={close}
                        className={({ isActive }) =>
                            `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-150
                            ${isActive
                                ? 'bg-blue-500/15 text-blue-400 shadow-sm shadow-blue-500/10'
                                : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800'
                            }`
                        }
                    >
                        <Icon size={18} />
                        {label}
                    </NavLink>
                ))}
            </nav>

            {/* User footer */}
            <div className="border-t border-slate-800 pt-4 mt-4">
                <div className="px-2 mb-3">
                    <p className="text-xs text-slate-500 truncate">Signed in as</p>
                    <p className="text-sm font-medium text-slate-200 truncate">{user?.fullName}</p>
                    <p className="text-xs text-slate-500 truncate">{user?.email}</p>
                </div>
                <button
                    id="sidebar-logout-btn"
                    onClick={logout}
                    className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-sm text-slate-400 hover:text-red-400 hover:bg-red-500/10 transition-all duration-150"
                >
                    <LogOut size={16} />
                    Sign Out
                </button>
            </div>
        </>
    );

    return (
        <>
            {/* Mobile top bar */}
            <div className="md:hidden fixed top-0 left-0 right-0 z-40 flex items-center justify-between px-4 py-3 bg-slate-900 border-b border-slate-800">
                <div className="flex items-center gap-2">
                    <div className="w-7 h-7 rounded-lg bg-gradient-to-br from-blue-500 to-violet-600 flex items-center justify-center">
                        <Wallet size={14} className="text-white" />
                    </div>
                    <span className="text-white font-bold text-base tracking-tight">FinPilot</span>
                </div>
                <button
                    onClick={() => setMobileOpen(o => !o)}
                    className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-all"
                    aria-label="Toggle menu"
                >
                    {mobileOpen ? <X size={20} /> : <Menu size={20} />}
                </button>
            </div>

            {/* Mobile drawer backdrop */}
            {mobileOpen && (
                <div
                    className="md:hidden fixed inset-0 z-30 bg-black/60 backdrop-blur-sm"
                    onClick={close}
                />
            )}

            {/* Mobile drawer */}
            <aside
                className={`md:hidden fixed top-0 left-0 h-full z-40 flex flex-col w-64 bg-slate-900 border-r border-slate-800 px-4 py-6 transition-transform duration-300
                    ${mobileOpen ? 'translate-x-0' : '-translate-x-full'}`}
            >
                {navContent}
            </aside>

            {/* Desktop sidebar */}
            <aside className="hidden md:flex flex-col w-60 min-h-screen bg-slate-900 border-r border-slate-800 px-4 py-6 flex-shrink-0">
                {navContent}
            </aside>
        </>
    );
};
