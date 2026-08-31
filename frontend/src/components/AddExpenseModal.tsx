import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Plus, X, Loader2, PlusCircle } from 'lucide-react';
import { expensesApi } from '../api/expenses';
import { categoriesApi } from '../api/categories';

export const AddExpenseModal: React.FC<{ onClose: () => void }> = ({ onClose }) => {
    const qc = useQueryClient();
    const [amount, setAmount] = useState('');
    const [description, setDescription] = useState('');
    const [expenseDate, setExpenseDate] = useState(new Date().toISOString().slice(0, 10));
    const [categoryId, setCategoryId] = useState<number | 'new' | ''>('');
    const [newCategoryName, setNewCategoryName] = useState('');

    const { data: catPage, isLoading: catsLoading } = useQuery({
        queryKey: ['categories'],
        queryFn: () => categoriesApi.list(0, 100).then(r => r.data),
    });

    // Fix: Backend enum (CategoryType.EXPENSE) serializes to uppercase 'EXPENSE'
    const categories = (catPage?.content ?? []).filter(c => c.type.toUpperCase() === 'EXPENSE');

    const addCategoryMutation = useMutation({
        mutationFn: categoriesApi.create,
        onSuccess: () => {
            qc.invalidateQueries({ queryKey: ['categories'] });
        },
    });

    const addExpenseMutation = useMutation({
        mutationFn: expensesApi.create,
        onSuccess: () => {
            qc.invalidateQueries({ queryKey: ['expenses'] });
            qc.invalidateQueries({ queryKey: ['budgets'] }); // in case budget spent amounts update
            onClose();
        },
    });

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!amount || !expenseDate) return;
        if (categoryId === 'new' && !newCategoryName.trim()) return;
        if (categoryId === '') return;

        let finalCategoryId = Number(categoryId);

        // Inline category creation
        if (categoryId === 'new') {
            try {
                const newCat = await addCategoryMutation.mutateAsync({
                    name: newCategoryName.trim(),
                    type: 'expense' // Backend enum accepts expense, mapped internally
                });
                finalCategoryId = newCat.data.id;
            } catch (err) {
                return; // Let the UI show error states if it fails
            }
        }

        addExpenseMutation.mutate({
            amount: parseFloat(amount),
            description: description || undefined,
            expenseDate,
            categoryId: finalCategoryId,
        });
    };

    const isPending = addExpenseMutation.isPending || addCategoryMutation.isPending;

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 w-full max-w-md shadow-2xl relative">
                <button
                    onClick={onClose}
                    className="absolute top-4 right-4 p-1 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
                >
                    <X size={20} />
                </button>

                <h2 className="text-xl font-bold text-white mb-6">Add Expense</h2>

                <form onSubmit={handleSubmit} className="space-y-4">
                    <div>
                        <label className="block text-sm font-medium text-slate-300 mb-1">Amount ($)</label>
                        <input
                            type="number"
                            step="0.01"
                            min="0.01"
                            required
                            value={amount}
                            onChange={e => setAmount(e.target.value)}
                            className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-slate-100 focus:outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/30"
                            placeholder="0.00"
                            disabled={isPending}
                        />
                    </div>

                    <div>
                        <label className="block text-sm font-medium text-slate-300 mb-1">Category</label>
                        <select
                            required
                            value={categoryId}
                            onChange={e => setCategoryId(e.target.value === 'new' ? 'new' : Number(e.target.value))}
                            className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-slate-100 focus:outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/30 disabled:opacity-50"
                            disabled={catsLoading || isPending}
                        >
                            <option value="">Select a category...</option>
                            {categories.map(c => (
                                <option key={c.id} value={c.id}>{c.name}</option>
                            ))}
                            <option disabled>──────────</option>
                            <option value="new">+ Create New Category</option>
                        </select>
                    </div>

                    {categoryId === 'new' && (
                        <div className="mt-4">
                            <label className="block text-sm font-medium text-slate-300 mb-1">New Category Name</label>
                            <div className="relative">
                                <PlusCircle className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-500 pointer-events-none" size={16} />
                                <input
                                    type="text"
                                    required
                                    autoFocus
                                    value={newCategoryName}
                                    onChange={e => setNewCategoryName(e.target.value)}
                                    className="w-full bg-slate-800/50 border border-blue-500/30 rounded-xl pl-9 pr-4 py-2.5 text-slate-100 placeholder-slate-500 focus:outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/30"
                                    placeholder="e.g. Travel, Utilities"
                                    disabled={isPending}
                                />
                            </div>
                        </div>
                    )}

                    <div>
                        <label className="block text-sm font-medium text-slate-300 mb-1">Date</label>
                        <input
                            type="date"
                            required
                            value={expenseDate}
                            onChange={e => setExpenseDate(e.target.value)}
                            className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-slate-100 focus:outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/30"
                            disabled={isPending}
                        />
                    </div>

                    <div>
                        <label className="block text-sm font-medium text-slate-300 mb-1">Description (Optional)</label>
                        <input
                            type="text"
                            value={description}
                            onChange={e => setDescription(e.target.value)}
                            className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-slate-100 focus:outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/30"
                            placeholder="Lunch at cafe"
                            disabled={isPending}
                        />
                    </div>

                    <button
                        type="submit"
                        disabled={isPending || !amount || !categoryId || (categoryId === 'new' && !newCategoryName.trim())}
                        className="w-full flex items-center justify-center gap-2 bg-blue-600 hover:bg-blue-500 text-white font-medium py-2.5 rounded-xl transition-all shadow-lg shadow-blue-500/20 disabled:opacity-50 disabled:shadow-none disabled:cursor-not-allowed mt-4"
                    >
                        {isPending ? <Loader2 size={18} className="animate-spin" /> : <Plus size={18} />}
                        Save Expense
                    </button>
                    {(addExpenseMutation.isError || addCategoryMutation.isError) && (
                        <p className="text-xs text-rose-400 text-center mt-2">
                            Failed to save. Please try again.
                        </p>
                    )}
                </form>
            </div>
        </div>
    );
};
