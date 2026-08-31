// Compress an image file to a Base64 string, max ~1.5MB size
export async function compressImage(file: File): Promise<{ base64: string; mimeType: string }> {
    return new Promise((resolve, reject) => {
        if (!file.type.startsWith('image/')) {
            reject(new Error('Object is not an image'));
            return;
        }

        const reader = new FileReader();
        reader.onerror = () => reject(new Error('Failed to read file'));
        reader.onload = (e) => {
            const img = new Image();
            img.onerror = () => reject(new Error('Failed to load image'));
            img.onload = () => {
                const MAX_WIDTH = 1200;
                const MAX_HEIGHT = 1600;
                let width = img.width;
                let height = img.height;

                if (width > height) {
                    if (width > MAX_WIDTH) {
                        height = Math.round(height * (MAX_WIDTH / width));
                        width = MAX_WIDTH;
                    }
                } else {
                    if (height > MAX_HEIGHT) {
                        width = Math.round(width * (MAX_HEIGHT / height));
                        height = MAX_HEIGHT;
                    }
                }

                const canvas = document.createElement('canvas');
                canvas.width = width;
                canvas.height = height;

                const ctx = canvas.getContext('2d');
                if (!ctx) {
                    reject(new Error('Failed to get canvas context'));
                    return;
                }

                ctx.drawImage(img, 0, 0, width, height);

                // Start with 0.8 quality and export to JPEG
                const mimeType = 'image/jpeg';
                const dataUrl = canvas.toDataURL(mimeType, 0.8);

                // base64 size check
                const base64Data = dataUrl.split(',')[1];
                const sizeInBytes = (base64Data.length * 3) / 4 - 2; // rough base64 byte size

                if (sizeInBytes > 2 * 1024 * 1024) {
                    reject(new Error(`Optimized image is still too large (${(sizeInBytes / 1024 / 1024).toFixed(1)}MB). Please use a smaller image.`));
                } else {
                    resolve({ base64: base64Data, mimeType });
                }
            };
            img.src = e.target?.result as string;
        };
        reader.readAsDataURL(file);
    });
}
