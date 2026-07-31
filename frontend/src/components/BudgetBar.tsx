import React from 'react';
import type { Budget } from '../types';
import { AlertTriangle } from 'lucide-react';

interface BudgetBarProps {
    budget: Budget;
    spent: number;
}

function fmtMoney(n: number) {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(n);
}

export const BudgetBar: React.FC<BudgetBarProps> = ({ budget, spent }) => {
    const pct = budget.amountLimit > 0 ? Math.min((spent / budget.amountLimit) * 100, 100) : 0;
    const remaining = budget.amountLimit - spent;
    const isOver = spent > budget.amountLimit;
    const isWarning = pct >= 80;

    const barColor = isOver
        ? 'bg-rose-500'
        : isWarning
            ? 'bg-amber-400'
            : 'bg-blue-500';

    return (
        <div className="bg-slate-800/60 border border-slate-700/50 rounded-xl p-4 hover:border-slate-600/70 transition-colors">
            <div className="flex items-center justify-between mb-2">
                <div className="flex items-center gap-2">
                    <span className="text-sm font-medium text-slate-200">{budget.categoryName}</span>
                    {isWarning && !isOver && (
                        <AlertTriangle size={13} className="text-amber-400" />
                    )}
                    {isOver && (
                        <AlertTriangle size={13} className="text-rose-400" />
                    )}
                </div>
                <span className="text-xs text-slate-500 capitalize">{budget.period}</span>
            </div>

            <div className="w-full h-2 rounded-full bg-slate-700 mb-2.5 overflow-hidden">
                <div
                    className={`h-full rounded-full transition-all duration-700 ${barColor}`}
                    style={{ width: `${pct}%` }}
                />
            </div>

            <div className="flex justify-between text-xs">
                <span className={isOver ? 'text-rose-400' : 'text-slate-400'}>
                    {fmtMoney(spent)} spent
                </span>
                <span className={remaining < 0 ? 'text-rose-400 font-medium' : 'text-slate-500'}>
                    {remaining < 0 ? `${fmtMoney(Math.abs(remaining))} over` : `${fmtMoney(remaining)} left`}
                    {' / '}{fmtMoney(budget.amountLimit)}
                </span>
            </div>
        </div>
    );
};
