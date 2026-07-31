import React from 'react';
import {
    AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip,
    BarChart, Bar, ResponsiveContainer
} from 'recharts';
import type { Expense } from '../types';

interface SpendingChartProps {
    expenses: Expense[];
}

function groupByDay(expenses: Expense[]) {
    const map: Record<string, number> = {};
    expenses.forEach(e => {
        const day = e.expenseDate.slice(0, 10);
        map[day] = (map[day] ?? 0) + e.amount;
    });
    return Object.entries(map)
        .sort(([a], [b]) => a.localeCompare(b))
        .slice(-30)
        .map(([date, total]) => ({ date: date.slice(5), total: +total.toFixed(2) }));
}

function groupByCategory(expenses: Expense[]) {
    const map: Record<string, number> = {};
    expenses.forEach(e => {
        const cat = e.categoryName;
        map[cat] = (map[cat] ?? 0) + e.amount;
    });
    return Object.entries(map)
        .sort(([, a], [, b]) => b - a)
        .slice(0, 8)
        .map(([category, total]) => ({ category, total: +total.toFixed(2) }));
}

const fmtUSD = (v: number) => `$${v.toLocaleString()}`;

export const SpendingTrendChart: React.FC<SpendingChartProps> = ({ expenses }) => {
    const data = groupByDay(expenses);
    if (data.length === 0) return null;

    return (
        <ResponsiveContainer width="100%" height={200}>
            <AreaChart data={data} margin={{ top: 4, right: 4, left: 0, bottom: 0 }}>
                <defs>
                    <linearGradient id="trendGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.3} />
                        <stop offset="95%" stopColor="#3b82f6" stopOpacity={0} />
                    </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" vertical={false} />
                <XAxis dataKey="date" tick={{ fill: '#64748b', fontSize: 11 }} axisLine={false} tickLine={false} />
                <YAxis tickFormatter={fmtUSD} tick={{ fill: '#64748b', fontSize: 11 }} axisLine={false} tickLine={false} width={58} />
                <Tooltip
                    contentStyle={{ background: '#0f172a', border: '1px solid #334155', borderRadius: 10, fontSize: 12 }}
                    labelStyle={{ color: '#94a3b8' }}
                    itemStyle={{ color: '#60a5fa' }}
                    formatter={(v: number) => [fmtUSD(v), 'Spent']}
                />
                <Area type="monotone" dataKey="total" stroke="#3b82f6" strokeWidth={2} fill="url(#trendGrad)" dot={false} />
            </AreaChart>
        </ResponsiveContainer>
    );
};

export const CategoryBarChart: React.FC<SpendingChartProps> = ({ expenses }) => {
    const data = groupByCategory(expenses);
    if (data.length === 0) return null;

    return (
        <ResponsiveContainer width="100%" height={200}>
            <BarChart data={data} layout="vertical" margin={{ top: 4, right: 16, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" horizontal={false} />
                <XAxis type="number" tickFormatter={fmtUSD} tick={{ fill: '#64748b', fontSize: 11 }} axisLine={false} tickLine={false} />
                <YAxis type="category" dataKey="category" tick={{ fill: '#94a3b8', fontSize: 11 }} axisLine={false} tickLine={false} width={90} />
                <Tooltip
                    contentStyle={{ background: '#0f172a', border: '1px solid #334155', borderRadius: 10, fontSize: 12 }}
                    labelStyle={{ color: '#94a3b8' }}
                    itemStyle={{ color: '#a78bfa' }}
                    formatter={(v: number) => [fmtUSD(v), 'Total']}
                />
                <Bar dataKey="total" fill="#8b5cf6" radius={[0, 6, 6, 0]} />
            </BarChart>
        </ResponsiveContainer>
    );
};
