"use strict";
// Replay the rendered canvas at a slower speed without changing Compose's animation clock.
(() => {
  if (!window.MediaRecorder || !HTMLCanvasElement.prototype.captureStream) return;
  const button = byId("capture-action");
  const status = byId("capture-status");
  const player = byId("review-player");
  const clip = byId("review-clip");
  const speed = byId("review-speed");
  const hint = status.textContent;
  let active;
  let url;
  byId("motion-review").hidden = false;

  // ComposeViewport mounts Skia inside an open shadow root on Wasm.
  function findCanvas(root) {
    const canvas = root.querySelector("canvas");
    if (canvas) return canvas;
    for (const element of root.querySelectorAll("*")) {
      if (!element.shadowRoot) continue;
      const nested = findCanvas(element.shadowRoot);
      if (nested) return nested;
    }
  }

  function reset() {
    const previous = active;
    active = null;
    if (previous?.state === "recording") previous.stop();
    clip.pause();
    clip.removeAttribute("src");
    if (url) URL.revokeObjectURL(url);
    url = null;
    player.hidden = true;
    status.textContent = hint;
    button.disabled = byId("advance").disabled;
  }
  dialog.addEventListener("close", reset);
  new MutationObserver(() => {
    if (byId("advance").disabled) reset();
    else button.disabled = !!active;
  }).observe(byId("advance"), {attributes:true, attributeFilter:["disabled"]});
  speed.addEventListener("change", () => { clip.playbackRate = Number(speed.value); });
  button.addEventListener("click", () => {
    reset();
    let stream;
    try {
      const canvas = findCanvas(frame.contentDocument.getElementById("playground"));
      stream = canvas.captureStream(30);
      const recorder = new MediaRecorder(stream);
      const chunks = [];
      recorder.ondataavailable = event => { if (event.data.size) chunks.push(event.data); };
      recorder.onstop = () => {
        stream.getTracks().forEach(track => track.stop());
        if (active !== recorder) return;
        active = null;
        button.disabled = false;
        if (!chunks.length) {
          status.textContent = "No frames recorded. Try another action.";
          return;
        }
        url = URL.createObjectURL(new Blob(chunks, {type:recorder.mimeType}));
        clip.src = url;
        clip.defaultPlaybackRate = clip.playbackRate = Number(speed.value);
        player.hidden = false;
        status.textContent = "Play or scrub the last action below.";
      };
      recorder.start();
      active = recorder;
      button.disabled = true;
      status.textContent = "Recording the preview…";
      setTimeout(() => { if (recorder.state === "recording") recorder.stop(); }, 2000);
      byId("advance").click();
    } catch {
      stream?.getTracks().forEach(track => track.stop());
      reset();
      status.textContent = "Canvas recording unavailable in this browser.";
    }
  });
})();
