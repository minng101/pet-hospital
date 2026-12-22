// Reconnect automatically when the notification system replaces <main>.
let lastVisitDay;
customElements.define('visit-picker', class extends HTMLElement {
    connectedCallback() {
        const slots = [...this.querySelectorAll('.schedule-item')];
        const bar = this.querySelector('.visit-days');
        const title = this.querySelector('.visit-heading');
        const submit = this.closest('form')?.querySelector('[type=submit]');
        const blocked = submit?.disabled;
        const days = [];
        const date = new Date(this.dataset.start + 'T00:00:00Z');
        for (let i = 0; i < 7; i++, date.setUTCDate(date.getUTCDate() + 1)) {
            const key = date.toISOString().slice(0,10);
            const items = slots.filter(slot => slot.dataset.day === key);
            const available = items.some(slot => !slot.classList.contains('disabled'));
            const button = document.createElement('button');
            button.type = 'button';
            button.disabled = !available;
            const week = i === 0 ? '今天' : i === 1 ? '明天' : '周' + '日一二三四五六'[date.getUTCDay()];
            const label = key.slice(5).replace('-', '/');
            button.innerHTML = '<span>' + week + '</span><strong>' + label + '</strong><small>' +
                (available ? '可约' : items.length ? '无余号' : '未排班') + '</small>';
            button.onclick = () => select(key);
            days.push({key, button, label});
        }
        bar.replaceChildren(...days.map(day => day.button));
        const select = key => {
            lastVisitDay = key;
            days.forEach(day => day.button.setAttribute('aria-pressed', day.key === key));
            for (const slot of slots) {
                slot.hidden = slot.dataset.day !== key;
                const radio = slot.querySelector('input');
                if (radio) {
                    if (slot.hidden) radio.checked = false;
                    radio.disabled = slot.hidden || slot.classList.contains('disabled');
                }
            }
            title.textContent = key ? key.slice(5).replace('-', '月') + '日 · 选择出诊时段' : '未来 7 天暂无可约时段';
            if (submit) submit.disabled = blocked || !key;
        };
        const checked = this.querySelector('input:checked')?.closest('.schedule-item').dataset.day;
        const open = days.filter(day => !day.button.disabled);
        select(checked || open.find(day => day.key === lastVisitDay)?.key || open[0]?.key);
        this.classList.add('ready');
    }
});
