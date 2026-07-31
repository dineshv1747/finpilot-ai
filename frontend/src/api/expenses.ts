import { client } from './client';
import type { Expense, PagedModel } from '../types';

export interface CreateExpenseRequest {
    amount: number;
    description?: string;
    expenseDate: string;   // ISO date yyyy-MM-dd
    categoryId: number;
}

export const expensesApi = {
    list: (page = 0, size = 20) =>
        client.get<PagedModel<Expense>>('/expenses', { params: { page, size, sort: 'expenseDate,desc' } }),

    create: (data: CreateExpenseRequest) =>
        client.post<Expense>('/expenses', data),

    update: (id: number, data: Partial<CreateExpenseRequest>) =>
        client.put<Expense>(`/expenses/${id}`, data),

    remove: (id: number) =>
        client.delete(`/expenses/${id}`),
};
