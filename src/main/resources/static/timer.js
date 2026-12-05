(function () {
    const el = document.getElementById('timer');
    if (!el) return;

    let remaining = parseInt(el.dataset.remaining, 10);
    const sessionId = el.dataset.sessionid;

    function render() {
        if (remaining < 0) remaining = 0;
        const m = Math.floor(remaining / 60).toString().padStart(2, '0');
        const s = (remaining % 60).toString().padStart(2, '0');
        el.textContent = m + ':' + s;
    }

    render();

    const tick = setInterval(function () {
        remaining -= 1;
        render();
        if (remaining <= 0) {
            clearInterval(tick);
            fetch('/exam/' + sessionId + '/finish', { method: 'POST' })
                .then(function () {
                    window.location.href = '/exam/' + sessionId + '/result';
                });
        }
    }, 1000);
})();
