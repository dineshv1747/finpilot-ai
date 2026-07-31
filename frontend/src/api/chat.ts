import { client } from './client';
import type { ChatMessageResponse } from '../types';

export interface ChatRequest {
    message: string;
}

export interface ChatResponse {
    response: string;
}

export const chatApi = {
    getHistory: () =>
        client.get<ChatMessageResponse[]>('/chat'),

    send: (message: string) =>
        client.post<ChatResponse>('/chat', { message } satisfies ChatRequest),

    clearHistory: () =>
        client.delete('/chat'),
};
