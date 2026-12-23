#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;  // corpo
uniform sampler2D Sampler3;  // desenhos que brilham
uniform sampler2D Sampler4;  // o que fica fosco num cromado
uniform sampler2D Sampler5;  // olhos
uniform sampler2D Sampler6;  // ambiente refletido
uniform sampler2D Sampler7;  // corpo de olhos fechados (cabecas que cochilam)
uniform sampler2D Sampler8;  // fosco de olhos fechados
uniform sampler2D Sampler9;  // tentaculos de sculk
uniform sampler2D Sampler10; // ossos de cristal e minerio

uniform mat3 IViewRotMat;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec3 Light0_Direction;
uniform ivec2 Heads;         // cabecas dormindo (mascara de bits), se ha olhos para desenhar
uniform vec4 Glow;           // desenho que brilha, corpo luminoso, pontas, tentaculos
uniform vec4 Chrome;         // cor do metal, quanto reflete
uniform vec4 Gem;            // cor do cristal, quanto brilha no escuro
uniform float GemMetal;
uniform vec4 Tint;           // cor acesa do sculk
uniform vec4 Ghost;          // fantasma: passada (0 nenhuma, 1 ossos de dentro, 2 corpo), opacidade, quanto a borda fecha, quanto clareia

in float vertexDistance;
in float shade;
in vec3 viewPos;
in vec3 bent;
in vec3 flatNormal;
in vec2 texCoord0;
flat in vec4 lightMapColor;
flat in vec4 overlayColor;
flat in int kind;
flat in int head;

out vec4 fragColor;

const int BODY = 0;
const int PIECE = 1;
const int TIP = 2;
const int TENDRIL = 3;
const int TENDRIL_LIT = 4;
const int GEM = 5;
const int GEM_TINTED = 6;

// a normal arredondada, do lado de quem ve (nas membranas das asas as duas faces ocupam o mesmo lugar)
vec3 facing() {
    return normalize(dot(flatNormal, viewPos) > 0.0 ? bent - 2.0 * flatNormal : bent);
}

vec3 environment() {
    vec3 r = IViewRotMat * reflect(normalize(viewPos), facing());
    vec3 env = textureLod(Sampler6, vec2(0.5 + 0.35 * (r.x + r.z), clamp(0.5 - 0.5 * r.y, 0.01, 0.99)), 0.0).rgb;
    return pow(env, vec3(1.45));
}

void main() {
    if (Ghost.x > 0.5 && (kind >= TENDRIL) != (Ghost.x < 1.5)) {
        discard;
    }
    bool asleep = head > 0 && (Heads.x >> head & 1) != 0;
    vec4 base;
    if (kind >= GEM) {
        base = textureLod(Sampler10, texCoord0, 0.0);
        if (kind == GEM_TINTED) {
            base.rgb *= Gem.rgb;
        }
    } else if (kind >= TENDRIL) {
        base = textureLod(Sampler9, texCoord0, 0.0);
        base.rgb *= Tint.rgb;
    } else if (asleep) {
        base = textureLod(Sampler7, texCoord0, 0.0);
    } else {
        base = textureLod(Sampler0, texCoord0, 0.0);
    }
    if (base.a < 0.1) {
        discard;
    }
    vec3 color = base.rgb * shade;
    vec3 added = vec3(0.0);
    if (kind >= GEM) {
        vec3 view = normalize(viewPos);
        if (GemMetal > 0.0 || base.a < 0.99) { // metais: alfa 250 na textura
            color = mix(color, environment() * (0.25 + base.rgb) * shade, 0.62);
        } else {
            // cristal: a borda clareia e as facetas viradas para a luz faiscam
            float rim = 1.0 - abs(dot(view, facing()));
            float spark = pow(max(dot(reflect(view, facing()), normalize(Light0_Direction)), 0.0), 24.0);
            color += base.rgb * rim * rim * 0.45 + vec3(0.55 * spark);
        }
        added = base.rgb * Gem.a;
    } else if (Chrome.a > 0.0 && kind <= TIP) {
        color = mix(color, environment() * Chrome.rgb * shade, Chrome.a);
        if (kind == BODY) {
            vec4 matte = asleep ? textureLod(Sampler8, texCoord0, 0.0) : textureLod(Sampler4, texCoord0, 0.0);
            if (matte.a >= 0.1) {
                color = matte.rgb * shade;
            }
        }
    }
    color = mix(overlayColor.rgb, color, overlayColor.a) * lightMapColor.rgb;
    color = linear_fog(vec4(color, 1.0), vertexDistance, FogStart, FogEnd, FogColor).rgb;

    if (kind <= TIP) {
        added += base.rgb * Glow.y;
    }
    if (kind == BODY) {
        if (Glow.x > 0.0) {
            added += textureLod(Sampler3, texCoord0, 0.0).rgb * Glow.x;
        }
        if (head > 0 && !asleep && Heads.y != 0) {
            vec4 eyes = textureLod(Sampler5, texCoord0, 0.0);
            added += eyes.rgb * step(0.004, eyes.a);
        }
    } else if (kind == TIP) {
        added += base.rgb * Glow.z;
    } else if (kind == TENDRIL_LIT) {
        added += base.rgb * Glow.w;
    }
    float alpha = 1.0;
    if (Ghost.x > 1.5) {
        // corpo de ectoplasma: transparente de frente, mais cheio e claro nas bordas, como uma bolha
        float rim = 1.0 - abs(dot(normalize(viewPos), facing()));
        rim *= rim;
        added += base.rgb * rim * Ghost.w;
        alpha = clamp(base.a * Ghost.y + rim * Ghost.z + dot(added, vec3(0.12)), 0.0, 0.96);
    }
    fragColor = vec4(color + added * linear_fog_fade(vertexDistance, FogStart, FogEnd), alpha) * ColorModulator;
}
