import random

def dot(a, b):
    return sum(x * y for x, y in zip(a, b))

def transpose(M):
    rows, cols = len(M), len(M[0])
    return [[M[r][c] for r in range(rows)] for c in range(cols)]

def mat_vec_mul(M, v):
    return [dot(row, v) for row in M]

def vec_sub(a, b):
    return [x - y for x, y in zip(a, b)]

def scalar_vec_mul(s, v):
    return [s * x for x in v]

def vec_mul(a, b):
    return [x * y for x, y in zip(a, b)]

def clip_list(lst, lo, hi):
    return [max(lo, min(hi, x)) for x in lst]

def softmax(lst):
    m = max(lst)
    e = [2.718281828459045 ** (x - m) for x in lst]
    s = sum(e)
    return [x / s for x in e]

def argmax(lst):
    return max(range(len(lst)), key=lambda i: lst[i])

def read_bin_uint8(path):
    with open(path, 'rb') as f:
        return list(f.read())

def reshape2d(flat, rows, cols):
    return [[float(flat[r * cols + c]) for c in range(cols)] for r in range(rows)]

class Neuron:
    def __init__(self, weights, bias):
        self._weights = weights
        self._bias = bias

    def getWeights(self):
        return self._weights

    def getBias(self):
        return self._bias

    def setWeights(self, weights):
        self._weights = weights

    def setBias(self, bias):
        self._bias = bias

    def t(self, x):
        return dot(x, self._weights) + self._bias

    def result(self, x, output_layer=False):
        t = self.t(x)
        return t if output_layer else max(0, t)

def relu_deriv(t):
    return [1 if v >= 0 else 0 for v in t]

def grad_output(t, y):
    s = softmax(t)
    return clip_list([s[i] - y[i] for i in range(len(s))], -1, 1)

def grad_hidden(dE_dh, t):
    return clip_list(vec_mul(dE_dh, relu_deriv(t)), -1, 1)

def grad_weights(x, delta):
    return [scalar_vec_mul(delta[i], x) for i in range(len(delta))]

def grad_bias(delta):
    return list(delta)

def grad_input(delta, layer):
    W = [n.getWeights() for n in layer]
    return mat_vec_mul(transpose(W), delta)

def update_layer(layer, x, delta, lr):
    dW = grad_weights(x, delta)
    db = grad_bias(delta)
    for i, n in enumerate(layer):
        n.setWeights(vec_sub(n.getWeights(), scalar_vec_mul(lr, dW[i])))
        n.setBias(n.getBias() - lr * db[i])

def forward(x, layer0, layer1, layer2):
    t0 = [n.t(x) for n in layer0]
    h0 = [max(0, v) for v in t0]
    t1 = [n.t(h0) for n in layer1]
    h1 = [max(0, v) for v in t1]
    t2 = [n.t(h1) for n in layer2]
    h2 = list(t2)
    return t0, h0, t1, h1, t2, h2

def backpropagation(x, t0, h0, t1, h1, t2, y, layer0, layer1, layer2, lr=0.0002):
    delta2 = grad_output(t2, y)
    update_layer(layer2, h1, delta2, lr)
    dE_dh1 = grad_input(delta2, layer2)
    delta1 = grad_hidden(dE_dh1, t1)
    update_layer(layer1, h0, delta1, lr)
    dE_dh0 = grad_input(delta1, layer1)
    delta0 = grad_hidden(dE_dh0, t0)
    update_layer(layer0, x, delta0, lr)

def neuralnet(size, inputs):
    limit = (2 / inputs) ** 0.5
    return [Neuron([random.uniform(-limit, limit) for _ in range(inputs)], 0.001) for _ in range(size)]

def evaluate(images, labels, layer0, layer1, layer2):
    correct = 0
    for idx in range(len(images)):
        _, _, _, _, t2, _ = forward(images[idx], layer0, layer1, layer2)
        if argmax(softmax(t2)) == int(labels[idx]):
            correct += 1
    return correct / len(images)

def save_weights(layer, path_w, path_b):
    with open(path_w, 'w') as f:
        for n in layer:
            f.write(' '.join(str(v) for v in n.getWeights()) + '\n')
    with open(path_b, 'w') as f:
        for n in layer:
            f.write(str(n.getBias()) + '\n')

raw_images = read_bin_uint8("train_images.bin")
raw_labels = read_bin_uint8("train_labels.bin")
raw_my_labels = read_bin_uint8("my_labels.bin")
raw_my_images = read_bin_uint8("my_images.bin")
images = reshape2d(raw_images, 60000, 2500)
labels = [float(v) for v in raw_labels]
my_labels = [float(v) for v in raw_my_labels]
my_images = reshape2d(raw_my_images, len(my_labels), 2500)
all_images = images + my_images
all_labels = labels + my_labels
indices = list(range(len(all_images)))
random.shuffle(indices)
shuffled_images = [all_images[i] for i in indices]
shuffled_labels = [all_labels[i] for i in indices]
split_at = int(len(all_images) * 0.9)
train_images = shuffled_images[:split_at]
train_labels = shuffled_labels[:split_at]
test_images  = shuffled_images[split_at:]
test_labels  = shuffled_labels[split_at:]
layer0 = neuralnet(128, 2500)
layer1 = neuralnet(64, 128)
layer2 = neuralnet(10, 64)
for epoch in range(5):
    perm = list(range(len(train_images)))
    random.shuffle(perm)
    for i, idx in enumerate(perm):
        if i % 1000 == 0:
            print(f"  {i}/{len(perm)}")
        x = train_images[idx]
        y = [0] * 10
        y[int(train_labels[idx])] = 1
        t0, h0, t1, h1, t2, h2 = forward(x, layer0, layer1, layer2)
        backpropagation(x, t0, h0, t1, h1, t2, y, layer0, layer1, layer2, lr=0.0002)
    acc = evaluate(test_images, test_labels, layer0, layer1, layer2)
    print(f"Эпоха {epoch + 1} {acc:.4f}")
    save_weights(layer0, "W0.txt", "b0.txt")
    save_weights(layer1, "W1.txt", "b1.txt")
    save_weights(layer2, "W2.txt", "b2.txt")

