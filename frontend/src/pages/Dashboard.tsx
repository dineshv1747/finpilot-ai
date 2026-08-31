import React, { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { DollarSign, TrendingUp, PiggyBank, ReceiptText, AlertTriangle, Plus } from 'lucide-react';
import { expensesApi } from '../api/expenses';
import { budgetsApi } from '../api/budgets';
import { StatCard } from '../components/StatCard';
import { BudgetBar } from '../components/BudgetBar';
import { SpendingTrendChart, CategoryBarChart } from '../components/SpendingChart';
import { Spinner, EmptyState } from '../components/Feedback';
import { AddExpenseModal } from '../components/AddExpenseModal';
import type { Expense } from '../types';

class ErrorBoundary extends React.Component<{ children: React.ReactNode }, { hasError: boolean, error?: string }> {
    constructor(props: { children: React.ReactNode }) {
        super(props);
        this.state = { hasError: false };
    }
    static getDerivedStateFromError(error: Error) { return { hasError: true, error: error.message }; }
    render() {
        if (this.state.hasError) return (
            <div className="p-6">
                <ErrorBanner message={`Something went wrong: ${this.state.error}`} />
            </div>
        );
        return this.props.children;
    }
}

const fmtMoney = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(n);

// Parse "yyyy-MM-dd" without timezone conversion (avoids off-by-one in UTC+)
function parseDateLocal(dateStr: string) {
    const [y, m, d] = dateStr.split('-').map(Number);
    return new Date(y, m - 1, d);
}

function currentMonthExpenses(expenses: Expense[]) {
    const now = new Date();
    const ym = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
    return expenses.filter(e => e.expenseDate.startsWith(ym));
}

const ErrorBanner: React.FC<{ message: string }> = ({ message }) => (
    <div className="flex items-center gap-3 px-4 py-3 rounded-xl bg-rose-950/40 border border-rose-800/50 text-rose-300 text-sm">
        <AlertTriangle size={16} className="text-rose-400 flex-shrink-0" />
        {message}
    </div>
);

export const Dashboard: React.FC = () => {
    const [isAddModalOpen, setIsAddModalOpen] = useState(false);

    const {
        data: expPage,
        isLoading: loadExp,
        isError: errExp,
    } = useQuery({
        queryKey: ['expenses'],
        queryFn: () => expensesApi.list(0, 200).then(r => r.data),
    });

    const {
        data: budgetPage,
        isLoading: loadBudget,
        isError: errBudget,
    } = useQuery({
        queryKey: ['budgets'],
        queryFn: () => budgetsApi.list().then(r => r.data),
    });

    const expenses = expPage?.content ?? [];
    const budgets = budgetPage?.content ?? [];

    const monthlyExpenses = useMemo(() => currentMonthExpenses(expenses), [expenses]);
    const totalThisMonth = useMemo(() => monthlyExpenses.reduce((s, e) => s + e.amount, 0), [monthlyExpenses]);
    const totalAll = useMemo(() => expenses.reduce((s, e) => s + e.amount, 0), [expenses]);
    const totalBudgeted = useMemo(() => budgets.reduce((s, b) => s + b.amountLimit, 0), [budgets]);

    const spentByCategory = useMemo(() => {
        const map: Record<number, number> = {};
        monthlyExpenses.forEach(e => {
            map[e.categoryId] = (map[e.categoryId] ?? 0) + e.amount;
        });
        return map;
    }, [monthlyExpenses]);

    const isLoading = loadExp || loadBudget;

    return (
        <ErrorBoundary>
            {/* pt-14 on mobile to clear the fixed top bar; md:pt-0 on desktop (no top bar) */}
            <div className="flex-1 overflow-y-auto bg-slate-950 p-4 md:p-6 pt-20 md:pt-6 space-y-6">
                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-white">Dashboard</h1>
                        <p className="text-sm text-slate-500 mt-0.5">
                            {new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
                        </p>
                    </div>
                    <button
                        onClick={() => setIsAddModalOpen(true)}
                        className="flex items-center gap-2 bg-blue-600 hover:bg-blue-500 text-white text-sm font-medium px-4 py-2 rounded-xl transition-all shadow-lg shadow-blue-500/20"
                    >
                        <Plus size={16} />
                        <span className="hidden sm:inline">Add Expense</span>
                        <span className="sm:hidden">Add</span>
                    </button>
                </div>

                {isAddModalOpen && <AddExpenseModal onClose={() => setIsAddModalOpen(false)} />}

                {/* Error banners */}
                {errExp && <ErrorBanner message="Could not load expenses. Check your connection and refresh." />}
                {errBudget && <ErrorBanner message="Could not load budgets. Check your connection and refresh." />}

                {isLoading ? (
                    <div className="flex justify-center pt-20"><Spinner className="w-8 h-8" /></div>
                ) : (
                    <>
                        {/* Stat cards */}
                        <div className="grid grid-cols-2 xl:grid-cols-4 gap-3 md:gap-4">
                            <StatCard
                                label="This Month"
                                value={fmtMoney(totalThisMonth)}
                                sub={`${monthlyExpenses.length} transactions`}
                                icon={<DollarSign size={28} className="text-blue-400" />}
                                accent="blue"
                            />
                            <StatCard
                                label="Total Tracked"
                                value={fmtMoney(totalAll)}
                                sub={`${expenses.length} total expenses`}
                                icon={<TrendingUp size={28} className="text-violet-400" />}
                                accent="violet"
                            />
                            <StatCard
                                label="Total Budgeted"
                                value={fmtMoney(totalBudgeted)}
                                sub={`${budgets.length} active budgets`}
                                icon={<PiggyBank size={28} className="text-emerald-400" />}
                                accent="emerald"
                            />
                            <StatCard
                                label="Budget Remaining"
                                value={fmtMoney(Math.max(totalBudgeted - totalThisMonth, 0))}
                                sub={totalBudgeted > 0 ? `${Math.round((totalThisMonth / totalBudgeted) * 100)}% used` : 'No budgets set'}
                                icon={<ReceiptText size={28} className="text-rose-400" />}
                                accent={totalThisMonth > totalBudgeted ? 'rose' : 'emerald'}
                            />
                        </div>

                        {/* Charts row */}
                        <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
                            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5">
                                <h2 className="text-sm font-semibold text-slate-300 mb-4">Spending Trend (30 days)</h2>
                                {expenses.length > 0
                                    ? <SpendingTrendChart expenses={expenses} />
                                    : <EmptyState icon={<TrendingUp size={36} />} title="No expense data yet" description='Tell the AI "I spent $30 on groceries today"' />
                                }
                            </div>
                            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5">
                                <h2 className="text-sm font-semibold text-slate-300 mb-4">By Category</h2>
                                {expenses.length > 0
                                    ? <CategoryBarChart expenses={expenses} />
                                    : <EmptyState icon={<ReceiptText size={36} />} title="No expense data yet" description='Tell the AI "I spent $30 on groceries today"' />
                                }
                            </div>
                        </div>

                        {/* Bottom row: budgets + recent expenses */}
                        <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
                            {/* Budget bars */}
                            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5">
                                <div className="flex items-center justify-between mb-4">
                                    <h2 className="text-sm font-semibold text-slate-300">Budget Status</h2>
                                    <span className="text-xs text-slate-600">Current period</span>
                                </div>
                                {budgets.length === 0 ? (
                                    <EmptyState icon={<PiggyBank size={36} />} title="No budgets set" description='Tell the AI "Set a $500 monthly grocery budget"' />
                                ) : (
                                    <div className="space-y-3">
                                        {budgets.map(b => (
                                            <BudgetBar
                                                key={b.id}
                                                budget={b}
                                                spent={spentByCategory[b.categoryId] ?? 0}
                                            />
                                        ))}
                                    </div>
                                )}
                            </div>

                            {/* Recent expenses */}
                            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5">
                                <div className="flex items-center justify-between mb-4">
                                    <h2 className="text-sm font-semibold text-slate-300">Recent Expenses</h2>
                                    <span className="text-xs text-slate-600">Latest 10</span>
                                </div>
                                {expenses.length === 0 ? (
                                    <EmptyState icon={<ReceiptText size={36} />} title="No expenses yet" description='Tell the AI "I spent $25 on lunch today"' />
                                ) : (
                                    <div className="divide-y divide-slate-800/50">
                                        {expenses.slice(0, 10).map(e => (
                                            <div key={e.id} className="flex items-center justify-between py-3">
                                                <div className="min-w-0">
                                                    <p className="text-sm text-slate-200 font-medium truncate">
                                                        {e.description ?? e.categoryName}
                                                    </p>
                                                    <p className="text-xs text-slate-600 mt-0.5">
                                                        {e.categoryName} · {parseDateLocal(e.expenseDate).toLocaleDateString('en-US', { month: 'short', day: 'numeric' })}
                                                    </p>
                                                </div>
                                                <span className="text-sm font-semibold text-rose-400 ml-3 flex-shrink-0">
                                                    -{fmtMoney(e.amount)}
                                                </span>
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </div>
                        </div>
                    </>
                )}
            </div>
        </ErrorBoundary>
    );
};
