import React, { createContext, useContext, useState, useEffect } from 'react';
import { type UserResponse } from '../types';
import { client } from '../api/client';

interface AuthContextType {
    user: UserResponse | null;
    isAuthenticated: boolean;
    isLoading: boolean;
    login: (email: string, password: string) => Promise<void>;
    register: (email: string, password: string, fullName: string) => Promise<void>;
    logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
    const [user, setUser] = useState<UserResponse | null>(null);
    const [isLoading, setIsLoading] = useState(true);

    // Initialize/refresh token session on mount
    useEffect(() => {
        const bootstrap = async () => {
            try {
                // Access /health first to seed the CSRF token on startup
                await client.get('/health');
                // Retrieve profile if refresh token is valid
                const res = await client.post<UserResponse>('/auth/refresh');
                setUser(res.data);
            } catch (err) {
                setUser(null);
            } finally {
                setIsLoading(false);
            }
        };
        bootstrap();
    }, []);

    const login = async (email: string, password: string) => {
        // Seed CSRF
        await client.get('/health').catch(() => { });
        const res = await client.post<UserResponse>('/auth/login', { email, password });
        setUser(res.data);
    };

    const register = async (email: string, password: string, fullName: string) => {
        // Seed CSRF
        await client.get('/health').catch(() => { });
        const res = await client.post<UserResponse>('/auth/register', { email, password, fullName });
        setUser(res.data);
    };

    const logout = async () => {
        try {
            await client.post('/auth/logout');
        } finally {
            setUser(null);
        }
    };

    return (
        <AuthContext.Provider
            value={{
                user,
                isAuthenticated: !!user,
                isLoading,
                login,
                register,
                logout,
            }}
        >
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => {
    const context = useContext(AuthContext);
    if (context === undefined) {
        throw new Error('useAuth must be used within an AuthProvider');
    }
    return context;
};
