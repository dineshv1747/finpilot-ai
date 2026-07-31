import puppeteer from 'puppeteer-core';
import path from 'path';

const artifactsDir = 'C:\\Users\\dinesh.v\\.gemini\\antigravity\\brain\\d90e6d1a-3788-4aff-8998-b464c3719c1f';

async function run() {
    console.log('Launching browser...');
    const browser = await puppeteer.launch({
        executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
        headless: true,
        args: ['--no-sandbox', '--disable-setuid-sandbox']
    });

    try {
        const page = await browser.newPage();
        await page.setViewport({ width: 1280, height: 800 });

        // 1. Visit Login
        console.log('1. Navigating to /login...');
        await page.goto('http://localhost:3000/login', { waitUntil: 'networkidle2' });

        // 2. Click Register
        console.log('2. Clicking "create a new account" link...');
        await page.click('a[href="/register"]');
        await page.waitForSelector('input[name="name"]');

        // 3. Test Invalid Submissions (short password)
        console.log('3. Filling registration with short password...');
        await page.type('input[name="name"]', 'Browser Test User');
        await page.type('input[type="email"]', `browsertest_${Date.now()}@example.com`);
        await page.type('input[name="password"]', 'pass');
        await page.type('input[name="confirmPassword"]', 'pass');

        console.log('Clicking submit for validation check...');
        await page.click('button[type="submit"]');
        await page.waitForFunction(
            () => document.body.innerText.includes('Password must be at least 8 characters long.')
        );
        console.log('Validation error message confirmed in DOM!');

        // Screenshot of the validation error screen
        console.log('Saving validation_error.png...');
        await page.screenshot({ path: path.join(artifactsDir, 'validation_error.png') });

        // 4. Test Valid Registration
        console.log('4. Inputting valid credentials...');
        await page.click('input[name="password"]', { clickCount: 3 });
        await page.keyboard.press('Backspace');
        await page.type('input[name="password"]', 'password123');

        await page.click('input[name="confirmPassword"]', { clickCount: 3 });
        await page.keyboard.press('Backspace');
        await page.type('input[name="confirmPassword"]', 'password123');

        console.log('Clicking Create Account...');
        await page.click('button[type="submit"]');

        // Wait for redirect to Dashboard
        console.log('Waiting for authentication and routing redirect to dashboard...');
        await page.waitForFunction(
            () => document.body.innerText.includes('Frontend Scaffolding Complete!')
        );
        console.log('Dashboard successfully reached!');

        // Check & display cookies
        const cookies = await page.cookies();
        console.log('--- STORED COOKIES ---');
        console.log(JSON.stringify(cookies, null, 2));

        // Save dashboard screenshot
        console.log('Saving dashboard_success.png...');
        await page.screenshot({ path: path.join(artifactsDir, 'dashboard_success.png') });

        // 5. Test Logout
        console.log('5. Clicking Sign Out...');
        // Click header sign-out button
        await page.click('button').catch(() => { });
        const buttons = await page.$$('button');
        for (const btn of buttons) {
            const text = await page.evaluate(el => el.textContent, btn);
            if (text && text.includes('Sign Out')) {
                await btn.click();
                break;
            }
        }

        // Wait for redirect back to login
        console.log('Waiting for redirect back to login screen...');
        await page.waitForSelector('input[name="email"]');
        await page.waitForFunction(
            () => document.body.innerText.includes('Welcome back')
        );
        console.log('Successfully logged out!');

        // Save logout screenshot
        console.log('Saving logged_out.png...');
        await page.screenshot({ path: path.join(artifactsDir, 'logged_out.png') });

        const cookiesAfterLogout = await page.cookies();
        console.log('--- COOKIES AFTER LOGOUT ---');
        console.log(JSON.stringify(cookiesAfterLogout, null, 2));

    } catch (err) {
        console.error('An error occurred during automation:', err);
    } finally {
        console.log('Closing browser...');
        await browser.close();
    }
}

run();
