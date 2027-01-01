(() => {
  const gallery = document.querySelector('.photos');
  const frames = [...gallery.querySelectorAll('figure')];
  const strip = gallery.querySelector('.strip');
  const viewer = document.querySelector('.viewer');
  const shot = viewer.querySelector('.view-shot');
  const [prev, next, close] = viewer.querySelectorAll('button');
  const motion = matchMedia('(prefers-reduced-motion: no-preference)');
  const ease = 'cubic-bezier(.22,.72,.18,1)';
  const count = frames.length;
  let current = 0;
  let closing = false;

  const buttons = frames.map((frame, index) => {
    const button = document.createElement('button');
    const preview = frame.querySelector('img').cloneNode();
    preview.alt = '';
    preview.removeAttribute('fetchpriority');
    button.type = 'button';
    button.setAttribute('aria-label', frame.querySelector('figcaption a').textContent);
    button.setAttribute('aria-controls', frame.id);
    button.setAttribute('aria-pressed', String(index === 0));
    button.append(preview);
    button.onclick = () => show(index);
    strip.append(button);
    const link = frame.querySelector('a');
    if (viewer.showModal) {
      link.setAttribute('aria-haspopup', 'dialog');
      link.onclick = event => {
        if (event.ctrlKey || event.metaKey || event.altKey || event.shiftKey) return;
        event.preventDefault();
        renderLarge();
        viewer.showModal();
        zoom(false);
      };
    }
    return button;
  });
  strip.style.setProperty('--count', count);
  strip.hidden = false;
  if (motion.matches) {
    frames[0].querySelector('img').animate?.([{transform:'scale(1.045)'}, {transform:'none'}], {duration:1050, easing:ease});
  }

  function renderLarge() {
    const frame = frames[current];
    shot.replaceChildren(frame.querySelector('img').cloneNode());
    viewer.querySelector('a').href = frame.querySelector('a').href;
    viewer.querySelector('span').textContent = (current + 1) + ' / ' + count + '　' + buttons[current].getAttribute('aria-label');
  }

  function show(index, direction = Math.sign(index - current)) {
    if (index === current || closing) return;
    const outgoing = frames[current].querySelector('img');
    current = index;
    frames.forEach((frame, i) => {
      frame.hidden = i !== index;
      buttons[i].setAttribute('aria-pressed', String(i === index));
    });
    strip.style.setProperty('--index', index);
    if (viewer.open) renderLarge();
    if (!motion.matches || !outgoing.animate) return;
    const frame = frames[index];
    const stage = viewer.open ? shot : frame.querySelector('a');
    const cover = outgoing.cloneNode();
    cover.alt = '';
    cover.className = 'outgoing';
    stage.querySelector('.outgoing')?.remove();
    stage.append(cover);
    const wipe = cover.animate([
      {clipPath:'inset(0 0 0 0)', transform:'translateX(0)'},
      {clipPath:direction > 0 ? 'inset(0 100% 0 0)' : 'inset(0 0 0 100%)', transform:'translateX(' + (-direction * 6) + '%)'}
    ], {duration:420, easing:ease});
    wipe.onfinish = wipe.oncancel = () => cover.remove();
    stage.firstElementChild.animate([
      {transform:'translateX(' + (direction * 5) + '%) scale(1.1)'},
      {transform:'none'}
    ], {duration:560, easing:ease});
    if (!viewer.open) frame.querySelector('figcaption').animate([
      {opacity:0, transform:'translateY(4px)'}, {opacity:1, transform:'none'}
    ], {duration:300, easing:ease});
  }

  function step(direction) {
    show((current + direction + count) % count, direction);
  }

  function navigate(event) {
    if (event.altKey || event.ctrlKey || event.metaKey) return;
    switch (event.key) {
      case 'ArrowLeft': step(-1); break;
      case 'ArrowRight': step(1); break;
      case 'Home': show(0); break;
      case 'End': show(count - 1); break;
      default: return;
    }
    event.preventDefault();
    if (!viewer.open) buttons[current].focus({preventScroll:true});
  }

  function zoom(back) {
    if (!motion.matches || !shot.animate) return;
    const from = frames[current].querySelector('a').getBoundingClientRect();
    const to = shot.getBoundingClientRect();
    if (!to.width || !from.width) return;
    const transform = 'translate(' + (from.left - to.left) + 'px,' + (from.top - to.top) + 'px) scale(' + (from.width / to.width) + ')';
    return shot.animate([{transform}, {transform:'none'}], {
      direction:back ? 'reverse' : 'normal',
      easing:back ? 'cubic-bezier(.45,0,.75,.45)' : ease,
      duration:back ? 240 : 380
    });
  }

  async function dismiss() {
    if (closing) return;
    closing = true;
    viewer.classList.add('closing');
    for (const animation of shot.getAnimations?.() || []) animation.finish();
    const animation = zoom(true);
    if (animation) await animation.finished.catch(() => {});
    viewer.close();
    viewer.classList.remove('closing');
    frames[current].querySelector('a').focus({preventScroll:true});
    closing = false;
  }

  prev.onclick = () => step(-1);
  next.onclick = () => step(1);
  close.onclick = dismiss;
  viewer.oncancel = event => { event.preventDefault(); dismiss(); };
  viewer.onclick = event => {
    if (event.target === viewer || shot.contains(event.target)) dismiss();
  };
  viewer.onkeydown = strip.onkeydown = navigate;

  for (const area of [gallery.querySelector('.frames'), shot]) {
    let start;
    area.addEventListener('touchstart', event => {
      start = event.touches.length === 1 ? event.touches[0] : null;
    }, {passive:true});
    area.addEventListener('touchend', event => {
      if (!start) return;
      const end = event.changedTouches[0];
      const dx = end.clientX - start.clientX;
      const dy = end.clientY - start.clientY;
      start = null;
      if (Math.abs(dx) < Math.max(40, Math.abs(dy) * 1.5)) return;
      if (event.cancelable) event.preventDefault();
      step(dx < 0 ? 1 : -1);
    }, {passive:false});
  }
})();
