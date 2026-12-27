"""Asks the model of the app about pictures it was not taught with, and says how much it calls junk.

It needs the photos, and `python data.py 1`.
"""

import numpy as np
from ai_edge_litert.interpreter import Interpreter

from join import APP

SURE = 0.7  # as in JunkModel.kt
ROWS = {
    "Ads": ["check ad", "test ad"],
    "Greetings, memes and drawings": ["check greeting", "test greeting", "test drawing"],
    "Screenshots": ["check screenshot", "test screenshot"],
    "Ordinary photos (wrong)": ["check keep", "test keep"],
    "Ordinary photos with signs, logos or paper (wrong)": ["check hard", "test hard"],
}

if __name__ == "__main__":
    model = Interpreter(str(APP), num_threads=2)
    model.allocate_tensors()
    ask, answer = model.get_input_details()[0]["index"], model.get_output_details()[0]["index"]
    group = np.load("work/list1.npz")["group"]
    pictures = np.load("work/pictures1.npy", mmap_mode="r")

    def is_junk(i):
        model.set_tensor(ask, pictures[i][None].astype(np.float32))
        model.invoke()
        return 1 - model.get_tensor(answer)[0][2] > SURE

    for name, groups in ROWS.items():
        found = [is_junk(i) for i in np.where(np.isin(group, groups))[0]]
        print(f"{name}: {sum(found)} of {len(found)}, {np.mean(found):.1%}")
