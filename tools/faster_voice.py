"""Makes a voice open faster: saves the model the way the engine rewrites it each time it opens it.

  python -I tools/faster_voice.py <model.onnx> <out.onnx>      needs onnxruntime

The sound is the same (checked here, with the randomness off). The file is bigger, as 16-bit weights become 32-bit ones.
"""
import sys
import numpy as np
import onnxruntime as ort


def session(path, out=None):
    o = ort.SessionOptions()
    o.intra_op_num_threads = 2
    if out:
        o.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_EXTENDED  # the next level is for one processor only
        o.optimized_model_filepath = out
    return ort.InferenceSession(path, o, providers=["CPUExecutionProvider"])


def sound(path):
    ids = np.random.RandomState(0).randint(3, 60, (1, 80)).astype(np.int64)
    return session(path).run(None, {"input": ids, "input_lengths": np.array([80], np.int64),
                                    "scales": np.array([0, 1, 0], np.float32)})[0]


if __name__ == "__main__":
    src, out = sys.argv[1:]
    session(src, out)
    a, b = sound(src), sound(out)
    if a.shape != b.shape or np.abs(a - b).max() > 1e-4:
        sys.exit("The sound changed")
    if session(src).get_modelmeta().custom_metadata_map != session(out).get_modelmeta().custom_metadata_map:
        sys.exit("The model's notes for the engine were lost")
    print("Same sound:", out)
