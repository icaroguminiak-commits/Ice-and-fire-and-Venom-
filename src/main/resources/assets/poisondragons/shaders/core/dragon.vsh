#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

// Dragao inteiro num desenho so. A malha fica parada na placa de video, com cada vertice no sistema da propria parte do
// corpo; por quadro so chegam as matrizes das partes (Bones).
in vec3 Position;
in vec4 Color;   // rgb: para onde a face se abre neste canto (arredonda o reflexo)
in vec2 UV0;
in ivec2 UV1;    // parte (indice em Bones), tipo de peca
in ivec2 UV2;    // cabeca (0 = nenhuma), reservado
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

layout(std140) uniform Bones {
    vec4 bone[3000];
};

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform mat4 Root;
uniform mat3 RootNormal;
uniform ivec4 LightOverlay;
uniform int BodyOnly;

out float vertexDistance;
out float shade;
out vec3 viewPos;
out vec3 bent;
out vec3 flatNormal;
out vec2 texCoord0;
flat out vec4 lightMapColor;
flat out vec4 overlayColor;
flat out int kind;
flat out int head;

void main() {
    kind = UV1.y;
    head = UV2.x;
    int b = UV1.x * 3;
    vec4 p = vec4(Position, 1.0);
    vec4 view = Root * vec4(dot(bone[b], p), dot(bone[b + 1], p), dot(bone[b + 2], p), 1.0);
    // cofatores: a normal certa mesmo quando a parte tem escala diferente em cada eixo
    vec3 x = vec3(bone[b].x, bone[b + 1].x, bone[b + 2].x);
    vec3 y = vec3(bone[b].y, bone[b + 1].y, bone[b + 2].y);
    vec3 z = vec3(bone[b].z, bone[b + 1].z, bone[b + 2].z);
    vec3 n = normalize(cross(y, z) * Normal.x + cross(z, x) * Normal.y + cross(x, y) * Normal.z);
    vec3 open = Color.rgb * 2.0 - 1.0;
    open = x * open.x + y * open.y + z * open.z;
    float size = length(open);

    flatNormal = normalize(RootNormal * n);
    bent = RootNormal * (n + (size > 1.0e-5 ? open / size * 0.62 : vec3(0.0)));
    viewPos = (ModelViewMat * view).xyz;
    gl_Position = BodyOnly != 0 && kind != 0 ? vec4(2.0, 2.0, 2.0, 1.0) : ProjMat * ModelViewMat * view;

    vertexDistance = fog_distance(ModelViewMat, IViewRotMat * view.xyz, FogShape);
    shade = minecraft_mix_light(Light0_Direction, Light1_Direction, flatNormal, vec4(1.0)).r;
    lightMapColor = texelFetch(Sampler2, LightOverlay.xy / 16, 0);
    overlayColor = texelFetch(Sampler1, LightOverlay.zw, 0);
    texCoord0 = UV0;
}
