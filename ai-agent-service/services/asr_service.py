import os
import platform
# 给 Windows 电脑配置 CUDA 显卡路径，让语音转文字更快
# Guard: CUDA DLL lookup only works on Windows
if os.name == 'nt':
    _cuda_base = os.environ.get("CUDA_PATH", r"C:\Program Files\NVIDIA GPU Computing Toolkit\CUDA\v12.6")
    _cuda_bin = os.path.join(_cuda_base, "bin")
    if os.path.isdir(_cuda_bin):
        os.add_dll_directory(_cuda_bin)
        if _cuda_bin not in os.environ.get("PATH", ""):
            os.environ["PATH"] = _cuda_bin + ";" + os.environ.get("PATH", "")


# 尝试导入 faster-whisper 语音模型，判断能不能用语音转文字
# Import faster-whisper only if on Windows or if CUDA is available
_asr_available = False
ASR_ENABLED = os.getenv("ASR_ENABLED", "true").lower() != "false"

if ASR_ENABLED:
    try:
        from faster_whisper import WhisperModel
        _asr_available = True
    except (ImportError, OSError) as e:
        _asr_available = False
        print(f"Warning: faster-whisper not available: {e}")

# 创建语音服务类，管理模型
class ASRService:
    def __init__(self):
        self._model = None

    @property
    def model(self):
        if not _asr_available:
            raise RuntimeError("ASR service not available (faster-whisper not installed or GPU not accessible)")
        if self._model is None:
            self._model = WhisperModel(
                "medium",
                device="cuda" if os.name == 'nt' else "cpu",
                compute_type="float16" if os.name == 'nt' else "int8",
            )
        return self._model
    # 把音频 bytes 转成文字（最核心方法）
    async def transcribe(self, audio_bytes: bytes) -> str:
        if not _asr_available:
            raise RuntimeError("ASR service not available")
        import tempfile
        tmp = tempfile.NamedTemporaryFile(suffix=".wav", delete=False)
        try:
            tmp.write(audio_bytes)
            tmp.close()
            segments, _ = self.model.transcribe(tmp.name, language=None)
            text = " ".join(seg.text.strip() for seg in segments)
            return text or ""
        finally:
            try:
                os.unlink(tmp.name)
            except OSError:
                pass


asr_service = ASRService()
