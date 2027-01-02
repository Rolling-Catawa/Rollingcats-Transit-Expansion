for (const group of document.querySelectorAll('.shots')) {
  const frames = [...group.querySelectorAll('figure')];
  for (const frame of frames) {
    frame.querySelector('a').title = '在新标签页查看原图';
  }
  if (frames.length < 2) continue;

  const controls = document.createElement('div');
  controls.className = 'stages';
  const original = document.createElement('a');
  original.textContent = '查看原图 ↗';
  original.target = '_blank';
  original.rel = 'noopener';
  original.href = frames[0].querySelector('a').href;
  let selected = 0;
  const buttons = frames.map((frame, i) => {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = frame.querySelector('strong').textContent;
    button.setAttribute('aria-pressed', String(i === 0));
    frame.hidden = i !== 0;
    button.onclick = async () => {
      selected = i;
      group.setAttribute('aria-busy', 'true');
      const image = frame.querySelector('img');
      image.loading = 'eager';
      if (image.decode) await image.decode().catch(() => {});
      if (selected !== i) return;
      frames.forEach((item, index) => {
        item.hidden = index !== i;
        buttons[index].setAttribute('aria-pressed', String(index === i));
      });
      original.href = frame.querySelector('a').href;
      group.removeAttribute('aria-busy');
    };
    controls.append(button);
    return button;
  });
  controls.append(original);
  group.prepend(controls);
}
