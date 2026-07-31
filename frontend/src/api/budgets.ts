import { client } from './client';
import type { Budget, PagedModel } from '../types';

export interface CreateBudgetRequest {
    amountLimit: number;
    period: 'weekly' | 'monthly';
    startDate: string;
    categoryId: number;
}

export const budgetsApi = {
    list: (page = 0, size = 50) =>
        client.get<PagedModel<Budget>>('/budgets', { params: { page, size } }),

    create: (data: CreateBudgetRequest) =>
        client.post<Budget>('/budgets', data),

    update: (id: number, data: Partial<CreateBudgetRequest>) =>
        client.put<Budget>(`/budgets/${id}`, data),

    remove: (id: number) =>
        client.delete(`/budgets/${id}`),
};
