import axios from 'axios';

export const client = axios.create({
    baseURL: '/api/v1',
    withCredentials: true,
});

// Helper to extract a cookie value by name
function getCookie(name: string): string | undefined {
    const value = `; ${document.cookie}`;
    const parts = value.split(`; ${name}=`);
    if (parts.length === 2) return parts.pop()?.split(';').shift();
    return undefined;
}

// Request interceptor to automatically add CSRF double-submits
client.interceptors.request.use((config) => {
    const csrfToken = getCookie('XSRF-TOKEN');
    if (csrfToken && config.headers) {
        config.headers['X-XSRF-TOKEN'] = csrfToken;
    }
    return config;
});

// Response interceptor to catch unauthorized calls
client.interceptors.response.use(
    (response) => response,
    async (error) => {
        const originalRequest = error.config;

        // Skip automatic retry for auth endpoints to prevent infinite refresh loops
        if (originalRequest.url?.includes('/auth/')) {
            return Promise.reject(error);
        }

        // If unauthorized and we haven't retried yet, try token refresh
        if (error.response?.status === 401 && !originalRequest._retry) {
            originalRequest._retry = true;
            try {
                // Use client (not bare axios) so X-XSRF-TOKEN interceptor fires
                await client.post('/auth/refresh');
                return client(originalRequest);
            } catch (refreshError) {
                // Refresh token failed or is missing, forward the ejection
                return Promise.reject(refreshError);
            }
        }
        return Promise.reject(error);
    }
);
