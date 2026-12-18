#version 150

in vec3 Position;

void main() {
    // вершины уже заданы в координатах экрана от -1 до 1: матрицы не нужны
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
