import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Send, Trash2, Bot, User, MessageSquare, Sparkles, AlertTriangle, Paperclip, X } from 'lucide-react';
import { chatApi } from '../api/chat';
import { Spinner, EmptyState } from '../components/Feedback';
import type { ChatMessageResponse } from '../types';
import { compressImage } from '../utils/image';

const SUGGESTIONS = [
    "Show me this month's spending summary",
    'Set a $400 monthly grocery budget',
    'I spent $35 on lunch today',
    'How much have I spent on entertainment?',
    'Forecast my expenses for next month',
    'List my 5 most recent expenses',
];

const MessageBubble: React.FC<{ msg: ChatMessageResponse }> = ({ msg }) => {
    const isUser = msg.role === 'user';
    return (
        <div className={`flex gap-3 ${isUser ? 'flex-row-reverse' : 'flex-row'}`}>
            {/* Avatar */}
            <div className={`flex-shrink-0 w-8 h-8 rounded-full flex items-center justify-center text-white
                ${isUser
                    ? 'bg-gradient-to-br from-blue-500 to-violet-600'
                    : 'bg-gradient-to-br from-slate-700 to-slate-800 border border-slate-600'
                }`}>
                {isUser ? <User size={14} /> : <Bot size={14} className="text-blue-400" />}
            </div>

            {/* Bubble */}
            <div className={`max-w-[75%] rounded-2xl px-4 py-3 text-sm leading-relaxed
                ${isUser
                    ? 'bg-blue-600/90 text-white rounded-tr-sm'
                    : 'bg-slate-800/80 border border-slate-700/60 text-slate-200 rounded-tl-sm'
                }`}>
                {msg.imageBase64 && (
                    <img
                        src={`data:${msg.imageMimeType};base64,${msg.imageBase64}`}
                        alt="Attached receipt"
                        className="w-full max-w-sm rounded-lg mb-3 border border-white/20 shadow-md"
                    />
                )}
                <p className="whitespace-pre-wrap">{msg.message}</p>
                <p className={`text-xs mt-1.5 ${isUser ? 'text-blue-200/70 text-right' : 'text-slate-600'}`}>
                    {new Date(msg.createdAt).toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' })}
                </p>
            </div>
        </div>
    );
};

const TypingIndicator: React.FC = () => (
    <div className="flex gap-3">
        <div className="flex-shrink-0 w-8 h-8 rounded-full bg-gradient-to-br from-slate-700 to-slate-800 border border-slate-600 flex items-center justify-center">
            <Bot size={14} className="text-blue-400" />
        </div>
        <div className="bg-slate-800/80 border border-slate-700/60 rounded-2xl rounded-tl-sm px-4 py-3">
            <div className="flex gap-1 items-center h-4">
                {[0, 1, 2].map(i => (
                    <span
                        key={i}
                        className="w-1.5 h-1.5 rounded-full bg-slate-500 animate-bounce"
                        style={{ animationDelay: `${i * 0.15}s` }}
                    />
                ))}
            </div>
        </div>
    </div>
);

// Reset textarea height to single row
function resetTextareaHeight(el: HTMLTextAreaElement | null) {
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = '44px';
}

export const Chat: React.FC = () => {
    const qc = useQueryClient();
    const bottomRef = useRef<HTMLDivElement>(null);
    const inputRef = useRef<HTMLTextAreaElement>(null);
    const fileInputRef = useRef<HTMLInputElement>(null);
    const [input, setInput] = useState('');
    const [attachedFile, setAttachedFile] = useState<{ base64: string; mimeType: string; previewUrl: string } | null>(null);
    const [sendError, setSendError] = useState<string | null>(null);

    const { data: history = [], isLoading } = useQuery({
        queryKey: ['chat-history'],
        queryFn: () => chatApi.getHistory().then(r => r.data),
    });

    const sendMutation = useMutation({
        mutationFn: (req: { msg: string, file: typeof attachedFile }) => {
            return chatApi.send({
                message: req.msg,
                imageBase64: req.file?.base64,
                imageMimeType: req.file?.mimeType
            }).then(r => r.data);
        },
        onMutate: async (req) => {
            setSendError(null);
            // Optimistic: add user message immediately
            const optimistic: ChatMessageResponse = {
                id: -Date.now(),
                role: 'user',
                message: req.msg,
                imageBase64: req.file?.base64,
                imageMimeType: req.file?.mimeType,
                createdAt: new Date().toISOString(),
            };
            await qc.cancelQueries({ queryKey: ['chat-history'] });
            const previous = qc.getQueryData<ChatMessageResponse[]>(['chat-history']);
            qc.setQueryData<ChatMessageResponse[]>(['chat-history'], old => [...(old ?? []), optimistic]);
            return { previous };
        },
        onSuccess: () => {
            // Refetch to get both user + assistant messages from server
            qc.invalidateQueries({ queryKey: ['chat-history'] });
            // Also refresh dashboard data since AI may have mutated expenses/budgets
            qc.invalidateQueries({ queryKey: ['expenses'] });
            qc.invalidateQueries({ queryKey: ['budgets'] });
        },
        onError: (_err, _msg, context) => {
            // Roll back optimistic update
            if (context?.previous !== undefined) {
                qc.setQueryData(['chat-history'], context.previous);
            }
            setSendError('Failed to send message — please try again.');
        },
    });

    const clearMutation = useMutation({
        mutationFn: () => chatApi.clearHistory(),
        onSuccess: () => qc.setQueryData(['chat-history'], []),
    });

    const handleSend = useCallback(() => {
        const msg = input.trim();
        if ((!msg && !attachedFile) || sendMutation.isPending) return;

        // Capture specific file state to avoid closure issues during mutation
        const filePayload = attachedFile;
        setInput('');
        setAttachedFile(null);
        resetTextareaHeight(inputRef.current);

        sendMutation.mutate({ msg, file: filePayload });
    }, [input, attachedFile, sendMutation]);

    const handleFileSelect = async (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
            setSendError(null);
            const { base64, mimeType } = await compressImage(file);
            setAttachedFile({ base64, mimeType, previewUrl: URL.createObjectURL(file) });
        } catch (err: any) {
            setSendError(err.message || 'Failed to process image');
        }
        if (fileInputRef.current) fileInputRef.current.value = '';
    };

    const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            handleSend();
        }
    };

    const handleSuggestion = (s: string) => {
        setInput(s);
        inputRef.current?.focus();
    };

    // Scroll to bottom whenever history updates or typing indicator appears
    useEffect(() => {
        bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [history, sendMutation.isPending]);

    return (
        // pt-14 on mobile to clear the fixed top bar
        <div className="flex-1 flex flex-col overflow-hidden bg-slate-950 pt-14 md:pt-0">
            {/* Header */}
            <div className="flex items-center justify-between px-4 md:px-6 py-4 border-b border-slate-800 bg-slate-900/60 backdrop-blur-md flex-shrink-0">
                <div className="flex items-center gap-3">
                    <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-blue-500 to-violet-600 flex items-center justify-center shadow-lg shadow-blue-500/20">
                        <Sparkles size={18} className="text-white" />
                    </div>
                    <div>
                        <h1 className="text-sm font-bold text-white">FinPilot AI</h1>
                        <p className="text-xs text-slate-500">Powered by Gemini function-calling</p>
                    </div>
                </div>
                <button
                    id="chat-clear-btn"
                    onClick={() => clearMutation.mutate()}
                    disabled={history.length === 0 || clearMutation.isPending}
                    className="flex items-center gap-1.5 px-3 py-1.5 text-xs text-slate-500 hover:text-rose-400 hover:bg-rose-500/10 border border-slate-800 hover:border-rose-500/30 rounded-lg transition-all disabled:opacity-30 disabled:cursor-not-allowed"
                >
                    <Trash2 size={13} />
                    Clear history
                </button>
            </div>

            {/* Messages */}
            <div className="flex-1 overflow-y-auto px-4 md:px-6 py-6 space-y-5">
                {isLoading ? (
                    <div className="flex justify-center pt-20"><Spinner className="w-8 h-8" /></div>
                ) : history.length === 0 ? (
                    <div className="h-full flex flex-col items-center justify-center gap-6">
                        <EmptyState
                            icon={<MessageSquare size={48} />}
                            title="Start a conversation"
                            description="Ask FinPilot AI to track expenses, set budgets, or analyse your spending"
                        />
                        {/* Quick suggestions */}
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 w-full max-w-lg">
                            {SUGGESTIONS.map(s => (
                                <button
                                    key={s}
                                    onClick={() => handleSuggestion(s)}
                                    className="text-left text-xs px-3 py-2.5 rounded-xl border border-slate-800 text-slate-400 hover:text-slate-200 hover:border-blue-500/40 hover:bg-blue-500/5 transition-all"
                                >
                                    {s}
                                </button>
                            ))}
                        </div>
                    </div>
                ) : (
                    <>
                        {history.map(msg => (
                            <MessageBubble key={msg.id} msg={msg} />
                        ))}
                        {sendMutation.isPending && <TypingIndicator />}
                        <div ref={bottomRef} />
                    </>
                )}
            </div>

            {/* Input bar */}
            <div className="flex-shrink-0 px-4 md:px-6 py-4 border-t border-slate-800 bg-slate-900/60 backdrop-blur-md">
                {sendError && (
                    <div className="flex items-center gap-2 text-xs text-rose-400 mb-2 px-1">
                        <AlertTriangle size={13} />
                        {sendError}
                    </div>
                )}

                {attachedFile && (
                    <div className="relative inline-block mb-3">
                        <img src={attachedFile.previewUrl} alt="Preview" className="h-16 w-16 object-cover rounded-xl border border-slate-700 brightness-90 shadow-lg" />
                        <button
                            onClick={() => setAttachedFile(null)}
                            className="absolute -top-2 -right-2 bg-slate-800 border border-slate-700 rounded-full p-1 text-slate-400 hover:text-rose-400 hover:bg-slate-900 shadow-xl transition-colors"
                        >
                            <X size={14} />
                        </button>
                    </div>
                )}

                <div className="flex items-end gap-3">
                    <input
                        type="file"
                        accept="image/*"
                        ref={fileInputRef}
                        className="hidden"
                        onChange={handleFileSelect}
                    />
                    <button
                        onClick={() => fileInputRef.current?.click()}
                        disabled={sendMutation.isPending}
                        className="flex-shrink-0 w-11 h-11 rounded-xl bg-slate-800/70 border border-slate-700 hover:bg-slate-700/80 text-slate-400 hover:text-slate-200 transition-all flex items-center justify-center disabled:opacity-50"
                        title="Attach receipt image"
                    >
                        <Paperclip size={18} />
                    </button>
                    <textarea
                        id="chat-input"
                        ref={inputRef}
                        rows={1}
                        value={input}
                        onChange={e => setInput(e.target.value)}
                        onKeyDown={handleKeyDown}
                        placeholder="Ask FinPilot anything about your finances..."
                        className="flex-1 resize-none rounded-xl bg-slate-800/70 border border-slate-700 text-sm text-slate-100 placeholder-slate-600 px-4 py-3 outline-none focus:border-blue-500/60 focus:ring-1 focus:ring-blue-500/20 transition-all max-h-36 overflow-y-auto"
                        style={{ minHeight: '44px' }}
                        onInput={e => {
                            const el = e.currentTarget;
                            el.style.height = 'auto';
                            el.style.height = `${Math.min(el.scrollHeight, 144)}px`;
                        }}
                    />
                    <button
                        id="chat-send-btn"
                        onClick={handleSend}
                        disabled={(!input.trim() && !attachedFile) || sendMutation.isPending}
                        className="flex-shrink-0 w-11 h-11 rounded-xl bg-blue-600 hover:bg-blue-500 disabled:opacity-40 disabled:cursor-not-allowed flex items-center justify-center transition-all shadow-lg shadow-blue-600/30 hover:shadow-blue-500/40"
                    >
                        {sendMutation.isPending ? <Spinner className="w-4 h-4" /> : <Send size={16} className="text-white" />}
                    </button>
                </div>
                <p className="text-xs text-slate-700 mt-2 text-center">
                    Press <kbd className="px-1 py-0.5 rounded-md bg-slate-800 text-slate-500 text-xs">Enter</kbd> to send &middot; <kbd className="px-1 py-0.5 rounded-md bg-slate-800 text-slate-500 text-xs">Shift+Enter</kbd> for new line
                </p>
            </div>
        </div>
    );
};
