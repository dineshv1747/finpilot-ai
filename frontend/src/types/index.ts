export interface UserResponse {
    id: number;
    email: string;
    fullName: string;
    createdAt: string;
}

export interface ChatMessageResponse {
    id: number;
    role: 'user' | 'assistant';
    message: string;
    imageBase64?: string;
    imageMimeType?: string;
    createdAt: string;
}

export type CategoryType = 'income' | 'expense';
export type BudgetPeriod = 'weekly' | 'monthly';

export interface Category {
    id: number;
    name: string;
    type: CategoryType;
}

export interface Expense {
    id: number;
    amount: number;
    description: string | null;
    expenseDate: string;
    categoryId: number;
    categoryName: string;
    createdAt: string;
}

export interface Budget {
    id: number;
    amountLimit: number;
    period: BudgetPeriod;
    startDate: string;
    categoryId: number;
    categoryName: string;
}

export interface BudgetStatus {
    budgetId: number;
    categoryName: string;
    period: BudgetPeriod;
    limitAmount: number;
    spentAmount: number;
    remainingAmount: number;
    percentUsed: number;
}

export interface PageMeta {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
}

export interface PagedModel<T> {
    content: T[];
    page: PageMeta;
}

export interface SpendingSummary {
    category: string;
    total: number;
}
