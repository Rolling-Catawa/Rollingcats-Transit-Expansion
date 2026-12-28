(() => {
  const gallery = document.querySelector('.photos');
  const frames = [...gallery.querySelectorAll('figure')];
  const strip = gallery.querySelector('.strip');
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
    button.addEventListener('click', () => show(index));
    strip.append(button);
    return button;
  });
  function show(index) {
    frames.forEach((frame, i) => {
      frame.hidden = i !== index;
      buttons[i].setAttribute('aria-pressed', String(i === index));
    });
  }
  strip.addEventListener('keydown', event => {
    const current = buttons.indexOf(event.target);
    if (current === -1 || event.altKey || event.ctrlKey || event.metaKey) return;
    const count = buttons.length;
    const next = {ArrowLeft:(current+count-1)%count, ArrowRight:(current+1)%count, Home:0, End:count-1}[event.key];
    if (!Number.isInteger(next)) return;
    event.preventDefault();
    show(next);
    buttons[next].focus();
  });
  strip.hidden = false;
})();
