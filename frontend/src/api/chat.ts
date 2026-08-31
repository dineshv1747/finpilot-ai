import { client } from './client';
import type { ChatMessageResponse } from '../types';

export interface ChatRequest {
    message: string;
    imageBase64?: string;
    imageMimeType?: string;
}

export interface ChatResponse {
    response: string;
}

export const chatApi = {
    getHistory: () =>
        client.get<ChatMessageResponse[]>('/chat'),

    send: (req: ChatRequest) =>
        client.post<ChatResponse>('/chat', req),

    clearHistory: () =>
        client.delete('/chat'),
};
