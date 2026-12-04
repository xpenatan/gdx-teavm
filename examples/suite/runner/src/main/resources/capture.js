(() => {
    const id = new URLSearchParams(location.search).get('example');
    let done = false;
    let log = '';
    const post = (name, body) => fetch('/__suite/' + name, {method: 'POST', body});
    function flush() {
        const text = log;
        log = '';
        return text ? post('log', text).catch(() => {}) : Promise.resolve();
    }
    for (const level of ['log', 'info', 'debug', 'warn', 'error']) {
        const original = console[level].bind(console);
        console[level] = (...args) => {
            if (log.length < 64000) log += '[' + level + '] ' + args.map(arg => arg?.stack || String(arg)).join(' ') + '\n';
            original(...args);
        };
    }
    const interval = setInterval(flush, 500);
    window.gdxExampleResult = async (reported, passed, detail) => {
        if (done) return;
        done = true;
        clearInterval(interval);
        if (reported !== id) { passed = false; detail = 'Result for unexpected case ' + reported; }
        try {
            if (!passed) {
                const canvas = document.querySelector('canvas');
                if (canvas) {
                    const blob = await new Promise(resolve => canvas.toBlob(resolve));
                    if (blob) await post('screenshot', blob);
                }
            }
        } finally {
            await flush();
            await post('result', passed ? 'PASS ' + id : 'FAIL ' + id + '\n' + detail);
        }
    };
    window.addEventListener('error', e => {
        if (e.error || e.message) window.gdxExampleResult(id, false, e.error?.stack || e.message);
        else if (e.target?.src) window.gdxExampleResult(id, false, 'Failed to load ' + e.target.src);
    }, true);
    window.addEventListener('unhandledrejection', e => window.gdxExampleResult(id, false, e.reason?.stack || String(e.reason)));
})();
