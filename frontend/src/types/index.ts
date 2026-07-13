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
    createdAt: string;
}
