#version 150

//goes from 0 to 1 every 20 minutes
uniform float GameTime;

in vec3 direction;

out vec4 fragColor;

//sky colors
const vec3 DARK = vec3(0.145, 0.110, 0.205);
const vec3 PURPLE = vec3(0.440, 0.270, 0.660);
const vec3 PINK = vec3(0.640, 0.340, 0.580);
const vec3 STAR = vec3(0.800, 0.700, 1.000);

//noise repeats every 64 cells, drift has to be a multiple of it to loop with GameTime
const float PERIOD = 64.0;

float hash(vec2 p)
{
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p)
{
    vec2 cell = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);

    float a = hash(mod(cell, PERIOD));
    float b = hash(mod(cell + vec2(1.0, 0.0), PERIOD));
    float c = hash(mod(cell + vec2(0.0, 1.0), PERIOD));
    float d = hash(mod(cell + vec2(1.0, 1.0), PERIOD));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

vec3 beams(vec3 dir)
{
    float flatLength = max(length(dir.xz), 0.001);
    vec2 around = dir.xz / flatLength;
    float slope = abs(dir.y) / flatLength;
    float drift = GameTime * PERIOD;

    //rings of beams around the camera, far ones look shorter and thinner
    vec3 light = vec3(0.0);
    float radius = 0.7;
    for (int i = 0; i < 7; i++)
    {
        vec2 pos = around * radius;
        float strength = noise(pos * 1.5 + vec2(drift, 17.0)) * 0.6 + noise(pos * 4.0 + vec2(31.0, -drift)) * 0.4;
        strength *= strength;

        //taller where the beam is stronger
        float height = 0.4 + strength * 4.0;
        float fade = 1.0 - smoothstep(0.0, 1.0, slope * radius / height);
        fade *= fade;

        float pink = smoothstep(0.55, 0.9, noise(pos * 0.8 + vec2(-drift, 47.0)));
        light += mix(PURPLE, PINK, pink) * strength * fade;

        radius *= 1.38;
    }

    //soft glow all around the horizon
    light = light * 0.55 + PURPLE * 0.25 * exp(-slope * slope * 9.0);

    //bright spots don't burn out
    return light / (1.0 + light * 0.75);
}

float stars(vec3 dir)
{
    //flat coordinates on the closest cube face
    vec3 a = abs(dir);
    vec2 uv;
    float face;
    if (a.y >= a.x && a.y >= a.z)
    {
        uv = dir.xz / a.y;
        face = dir.y > 0.0 ? 0.0 : 1.0;
    }
    else if (a.x >= a.z)
    {
        uv = dir.zy / a.x;
        face = dir.x > 0.0 ? 2.0 : 3.0;
    }
    else
    {
        uv = dir.xy / a.z;
        face = dir.z > 0.0 ? 4.0 : 5.0;
    }

    vec2 pos = (uv + 1.0) * 24.0;
    vec2 cell = floor(pos) + face * 101.0;

    //only some cells have a star
    float chance = hash(cell + 7.0);
    if (chance > 0.2) return 0.0;

    //random spot and rotation
    vec2 spot = 0.2 + 0.6 * vec2(hash(cell + 19.0), hash(cell + 43.0));
    vec2 offset = fract(pos) - spot;
    float angle = hash(cell + 71.0) * 6.2832;
    offset = mat2(cos(angle), -sin(angle), sin(angle), cos(angle)) * offset;

    //square with soft edges
    float size = 0.05 + 0.05 * hash(cell + 89.0);
    float edge = length(fwidth(dir)) * 24.0;
    float square = 1.0 - smoothstep(size - edge * 0.5, size + edge * 0.5, max(abs(offset.x), abs(offset.y)));

    //most are dim
    float brightness = hash(cell + 113.0);
    brightness = 0.12 + 0.88 * brightness * brightness * brightness * brightness;

    //hidden behind the beams at the horizon
    return square * brightness * smoothstep(0.02, 0.3, a.y);
}

void main()
{
    vec3 dir = normalize(direction);
    vec3 color = DARK + beams(dir) + STAR * stars(dir);

    //hides color banding
    color += (hash(gl_FragCoord.xy) - 0.5) / 255.0;

    fragColor = vec4(color, 1.0);
}
