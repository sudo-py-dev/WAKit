"""Joins the two taught models in one small file for the app. Its answer is the middle of the two."""

from pathlib import Path

import tensorflow as tf
from tensorflow.python.framework.convert_to_constants import convert_variables_to_constants_v2

APP = Path("../app/src/main/assets/junk.tflite")

if __name__ == "__main__":
    models = [tf.keras.models.load_model(f"models/{name}.keras", compile=False) for name in ("one", "two")]

    @tf.function(input_signature=[tf.TensorSpec((1, 224, 224, 3), tf.float32)])
    def both(photo):
        return sum(model(photo, training=False) for model in models) / len(models)

    # Without this the file is made without the numbers of the models
    whole = convert_variables_to_constants_v2(both.get_concrete_function())
    converter = tf.lite.TFLiteConverter.from_concrete_functions([whole])
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.target_spec.supported_types = [tf.float16]
    print(APP.write_bytes(converter.convert()), "bytes")
