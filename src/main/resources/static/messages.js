(() => {
    const box = document.querySelector('.inbox');
    const badge = box.querySelector('b'), all = box.querySelector('button');
    const list = box.querySelector('.inbox-items'), status = box.querySelector('small');
    const toast = document.querySelector('.inbox-toast');
    const api = '/user/messages';
    let ids, signature, latest, timer, pending = false, dirty = false, busy = false;

    document.addEventListener('click', e => {
        if (!box.contains(e.target)) box.open = false;
    });
    document.addEventListener('keydown', e => {
        if (e.key === 'Escape') box.open = false;
    });
    for (const event of ['input', 'change']) {
        document.addEventListener(event, e => {
            if (e.target.closest('main form')) dirty = true;
        });
    }
    function notify(text) {
        toast.textContent = text;
        toast.hidden = false;
        clearTimeout(timer);
        timer = setTimeout(() => toast.hidden = true, 5500);
    }
    async function read(id, every = false) {
        const res = await fetch(api + '/read', {
            method:'POST', body:new URLSearchParams({id, all:every}), redirect:'error'
        });
        if (!res.ok || typeof await res.json() !== 'number') throw Error();
    }
    all.onclick = async () => {
        try { await read(latest, true); await poll(); }
        catch { notify('未能标记已读，请稍后重试'); }
    };
    function row(item) {
        const link = document.createElement('a');
        link.href = item.link;
        link.classList.toggle('unread', !item.seen);
        link.textContent = item.body;
        const time = document.createElement('time');
        time.textContent = item.time;
        link.append(time);
        link.onclick = async e => {
            if (item.seen || e.ctrlKey || e.metaKey) return;
            e.preventDefault();
            try { await read(item.id); } catch { notify('标记已读失败'); }
            location.assign(link.href);
        };
        return link;
    }
    // Protect drafts and the prescription editor's event listeners.
    function editing() {
        return dirty || document.activeElement?.closest('main form') ||
            location.pathname.startsWith('/doctor/treat/');
    }
    async function updatePage() {
        if (!pending || editing()) return;
        const res = await fetch(location.href, {cache:'no-store', redirect:'error'});
        if (!res.ok) throw Error();
        const doc = new DOMParser().parseFromString(await res.text(), 'text/html');
        const main = doc.querySelector('main');
        if (!main || doc.querySelector('.inbox')?.dataset.user !== box.dataset.user || editing()) return;
        document.querySelector('main').replaceWith(main);
        pending = false;
    }
    async function poll() {
        if (busy) return;
        busy = true;
        try {
            const res = await fetch(api, {cache:'no-store'});
            if (res.redirected) return location.reload();
            if (!res.ok) throw Error();
            const data = await res.json();
            if (String(data.user) !== box.dataset.user) return location.reload();
            const fresh = data.items.filter(m => ids && !ids.has(m.id));
            if (fresh.length || (!ids && data.unread)) pending = true;
            if (fresh.length) notify(fresh[0].body + (fresh.length > 1 ? ' 等 ' + fresh.length + ' 条消息' : ''));
            ids = new Set(data.items.map(m => m.id));
            latest = data.items[0]?.id;
            badge.hidden = !data.unread;
            badge.textContent = data.unread > 99 ? '99+' : data.unread;
            all.disabled = !data.unread;
            const key = JSON.stringify(data.items);
            if (signature !== key) {
                list.replaceChildren(...data.items.map(row));
                if (!latest) list.textContent = '暂无消息';
                signature = key;
            }
            await updatePage();
            status.textContent = pending ? '已保留当前表单，请留意最新消息' : '最近 30 条';
        } catch {
            status.textContent = '连接暂时中断，正在重试…';
        } finally { busy = false; }
    }
    poll();
    setInterval(poll, 3000);
    window.addEventListener('focus', poll);
})();
