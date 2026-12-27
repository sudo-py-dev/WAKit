"""Teaches one model, all of it, for one round. About 25 to 40 minutes on 4 cores, without a graphics card.

python train.py 1    python train.py 2
"""

import sys

import numpy as np
import tensorflow as tf

from get import START

keras = tf.keras
BATCH = 64
WARM_UP = 300
PLANS = {1: ("one", 5, 5e-4), 2: ("two", 7, 6e-4)}  # name, times through all pictures, speed


def build():
    base = keras.applications.MobileNetV3Small(
        input_shape=(224, 224, 3), include_top=False, weights=f"work/{START}", pooling="avg"
    )
    photo = keras.Input((224, 224, 3))
    x = keras.layers.Dropout(0.3)(base(photo, training=False))
    return keras.Model(photo, keras.layers.Dense(3, "softmax", name="kind")(x))


def vary(picture, answer, weight):
    """Another cut and other light each time, so the model does not learn the pictures by heart."""
    x = tf.cast(picture, tf.float32)
    side = tf.random.uniform([], 190, 225, tf.int32)
    x = tf.image.resize(tf.image.random_crop(x, [side, side, 3]), [224, 224])
    x = tf.image.random_contrast(tf.image.random_brightness(x, 25), 0.8, 1.2)
    x = tf.image.random_saturation(tf.clip_by_value(x, 0, 255) / 255, 0.7, 1.3) * 255
    return tf.clip_by_value(x, 0, 255), tf.one_hot(answer, 3), weight


def lessons(number, times):
    known = np.load(f"work/list{number}.npz")
    pictures = np.load(f"work/pictures{number}.npy", mmap_mode="r")
    answer, weight = known["answer"], known["weight"].astype("f4")
    train = np.where(known["group"] == "train")[0]
    rng = np.random.default_rng(0)

    def each():
        for _ in range(times + 1):
            for i in rng.permutation(train):
                yield pictures[i], answer[i], weight[i]

    spec = tf.TensorSpec((224, 224, 3), tf.uint8), tf.TensorSpec((), tf.int64), tf.TensorSpec((), tf.float32)
    data = tf.data.Dataset.from_generator(each, output_signature=spec)
    return data.map(vary, 2).batch(BATCH).prefetch(4), len(train) // BATCH


if __name__ == "__main__":
    name, times, speed = PLANS[int(sys.argv[1])]
    data, steps = lessons(int(sys.argv[1]), times)
    model = build()
    pace = keras.optimizers.schedules.CosineDecay(
        1e-5, steps * times - WARM_UP, warmup_target=speed, warmup_steps=WARM_UP
    )
    model.compile(
        keras.optimizers.AdamW(pace, weight_decay=1e-3), keras.losses.CategoricalCrossentropy(label_smoothing=0.05)
    )
    model.fit(data, epochs=times, steps_per_epoch=steps, verbose=2)
    keras.Model(model.input, model.output).save(f"models/{name}.keras")  # without what only the teaching needs
