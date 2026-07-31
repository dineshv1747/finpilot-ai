import { client } from './client';
import type { Category, PagedModel } from '../types';

export interface CreateCategoryRequest {
    name: string;
    type: 'income' | 'expense';
}

export const categoriesApi = {
    list: (page = 0, size = 100) =>
        client.get<PagedModel<Category>>('/categories', { params: { page, size } }),

    create: (data: CreateCategoryRequest) =>
        client.post<Category>('/categories', data),
};
