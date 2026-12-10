import os
import tempfile
import gradio as gr
import spaces
import soundfile as sf
from voxcpm import VoxCPM

MODEL_ID = "openbmb/VoxCPM2"
model = None

def load_model():
    global model
    if model is None:
        model = VoxCPM.from_pretrained(MODEL_ID, load_denoiser=False)
    return model

@spaces.GPU(duration=300)
def synthesize(text, reference_audio):
    text = (text or "").strip()
    if not text:
        raise gr.Error("စာသားထည့်ပါ။")
    if not reference_audio:
        raise gr.Error("ကိုယ့်အသံနမူနာ WAV/MP3 ဖိုင်ရွေးပါ။")
    m = load_model()
    wav = m.generate(
        text=text,
        reference_wav_path=reference_audio,
        cfg_value=2.0,
        inference_timesteps=10,
    )
    path = os.path.join(tempfile.gettempdir(), f"my_voice_{os.getpid()}_{next(tempfile._get_candidate_names())}.wav")
    sf.write(path, wav, m.tts_model.sample_rate)
    return path

with gr.Blocks(title="My Voice AI") as demo:
    gr.Markdown("# 🎙️ My Voice AI\nမြန်မာ / English — ကိုယ့်အသံနမူနာနဲ့ အသံဖန်တီးပါ။")
    text = gr.Textbox(label="အသံထွက်စေချင်တဲ့ စာသား", lines=5)
    audio = gr.Audio(label="ကိုယ့်အသံနမူနာ (WAV / MP3)", type="filepath")
    go = gr.Button("အသံဖန်တီးရန်", variant="primary")
    result = gr.Audio(label="ထုတ်လုပ်ပြီးသောအသံ", type="filepath")
    go.click(synthesize, inputs=[text, audio], outputs=result, api_name="synthesize")

demo.queue()
demo.launch()
