"""Tasbih beads for the app: own models, own light, rendered with Cycles. usage: beads.py what variant size samples"""
import bpy, sys, math, random
from mathutils import Vector, Euler
what, var, size, spp = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4])
R = random.Random(hash((what, var)) if False else sum(map(ord, what)) * 31 + var * 977)
bpy.ops.wm.read_factory_settings(use_empty=True)
S = bpy.context.scene; C = S.collection
S.render.engine = 'CYCLES'; cy = S.cycles; cy.samples = spp; cy.use_denoising = True; cy.denoiser = 'OPENIMAGEDENOISE'
cy.max_bounces = 24; cy.transmission_bounces = 18; cy.glossy_bounces = 8; cy.volume_bounces = 2; cy.transparent_max_bounces = 16
cy.caustics_refractive = True; cy.caustics_reflective = True; cy.blur_glossy = 0.3; cy.sample_clamp_indirect = 12
S.render.film_transparent = True; S.render.image_settings.file_format = 'PNG'; S.render.image_settings.color_mode = 'RGBA'
S.view_settings.view_transform = 'Standard'; S.view_settings.look = 'None'

def mat(name):
    m = bpy.data.materials.new(name); m.use_nodes = True; return m, m.node_tree.nodes, m.node_tree.links
def obj(mesh, name, m):
    o = bpy.data.objects.new(name, mesh); C.objects.link(o)
    if m: o.data.materials.append(m)
    return o
def prim(fn, m, smooth=True, **k):
    fn(**k); o = bpy.context.object
    if m: o.data.materials.append(m)
    if smooth: bpy.ops.object.shade_smooth()
    return o
def ramp(n, stops):
    r = n.new('ShaderNodeValToRGB'); e = r.color_ramp.elements
    e[0].position, e[0].color = stops[0][0], (*stops[0][1], 1); e[1].position, e[1].color = stops[-1][0], (*stops[-1][1], 1)
    for p, c in stops[1:-1]: q = e.new(p); q.color = (*c, 1)
    return r
def noise(n, l, scale, detail=6, rough=.6, dist=0, off=0, vec=None, kind='ShaderNodeTexNoise'):
    tc = n.new('ShaderNodeTexCoord'); mp = n.new('ShaderNodeMapping'); mp.inputs['Location'].default_value = (off, off * 1.7, off * .6)
    if vec: mp.inputs['Scale'].default_value = vec
    l.new(tc.outputs['Object'], mp.inputs[0]); t = n.new(kind); l.new(mp.outputs[0], t.inputs['Vector']); t.inputs['Scale'].default_value = scale
    if 'Detail' in t.inputs: t.inputs['Detail'].default_value = detail
    if 'Roughness' in t.inputs: t.inputs['Roughness'].default_value = rough
    if 'Distortion' in t.inputs: t.inputs['Distortion'].default_value = dist
    return t
OFF = var * 7.3 + 1.1
def gold(engraved=True):
    m, n, l = mat('gold'); b = n['Principled BSDF']; b.inputs['Metallic'].default_value = 1; b.inputs['Roughness'].default_value = .20
    b.inputs['Base Color'].default_value = (.95, .60, .20, 1)
    t = noise(n, l, 9, 5, .65); r = ramp(n, [(.30, (.72, .40, .12)), (.55, (1, .72, .31))]); l.new(t.outputs[0], r.inputs[0]); l.new(r.outputs[0], b.inputs['Base Color']); return m

def body():
    m, n, l = mat(what); b = n['Principled BSDF']; I = b.inputs; out = n['Material Output']
    def coat(w=1, r=.03): I['Coat Weight'].default_value = w; I['Coat Roughness'].default_value = r
    if what == 'amber':
        I['Base Color'].default_value = (1, .74, .34, 1); I['Transmission Weight'].default_value = 1; I['Roughness'].default_value = .015; I['IOR'].default_value = 1.54
        va = n.new('ShaderNodeVolumeAbsorption'); va.inputs['Color'].default_value = (1, .40, .02, 1); va.inputs['Density'].default_value = .72
        vs = n.new('ShaderNodeVolumeScatter'); vs.inputs['Color'].default_value = (1, .52, .10, 1); vs.inputs['Anisotropy'].default_value = .45
        t = noise(n, l, 1.5, 5, .6, 1.4, OFF); r = ramp(n, [(.50, (.02, .02, .02)), (.78, (.55, .55, .55))]); l.new(t.outputs[0], r.inputs[0]); l.new(r.outputs[0], vs.inputs['Density'])
        ad = n.new('ShaderNodeAddShader'); l.new(va.outputs[0], ad.inputs[0]); l.new(vs.outputs[0], ad.inputs[1]); l.new(ad.outputs[0], out.inputs['Volume'])
        lp = n.new('ShaderNodeLightPath'); tb = n.new('ShaderNodeBsdfTransparent'); tb.inputs[0].default_value = (1, .86, .62, 1); ms = n.new('ShaderNodeMixShader'); l.new(lp.outputs['Is Shadow Ray'], ms.inputs[0]); l.new(b.outputs[0], ms.inputs[1]); l.new(tb.outputs[0], ms.inputs[2]); l.new(ms.outputs[0], out.inputs['Surface'])
    elif what == 'aqiq':
        w = noise(n, l, .55, 5, .62, 5.5, OFF, (.8, 1, 1), 'ShaderNodeTexWave'); w.bands_direction = 'DIAGONAL'
        r = ramp(n, [(0, (.13, .005, .003)), (.35, (.36, .016, .006)), (.7, (.62, .055, .014)), (.95, (.74, .10, .025)), (1, (.84, .24, .09))]); l.new(w.outputs[0], r.inputs[0]); l.new(r.outputs[0], I['Base Color'])
        I['Subsurface Weight'].default_value = .7; I['Subsurface Radius'].default_value = (1, .25, .1); I['Subsurface Scale'].default_value = .5; I['Roughness'].default_value = .12; coat()
    elif what == 'lapis':
        t = noise(n, l, 2.1, 8, .62, .6, OFF); r = ramp(n, [(.30, (.004, .010, .11)), (.52, (.010, .045, .36)), (.68, (.03, .11, .55)), (.80, (.42, .50, .72))]); l.new(t.outputs[0], r.inputs[0])
        g = noise(n, l, 17, 3, .7, 0, OFF); gr = ramp(n, [(.655, (0, 0, 0)), (.69, (1, 1, 1))]); l.new(g.outputs[0], gr.inputs[0])
        mx = n.new('ShaderNodeMix'); mx.data_type = 'RGBA'; l.new(gr.outputs[0], mx.inputs['Factor']); l.new(r.outputs[0], mx.inputs[6]); mx.inputs[7].default_value = (1, .66, .24, 1)
        l.new(mx.outputs[2], I['Base Color']); l.new(gr.outputs[0], I['Metallic']); I['Roughness'].default_value = .22; coat()
    elif what == 'firuza':
        t = noise(n, l, 1.4, 5, .6, .4, OFF); r = ramp(n, [(.3, (.02, .52, .56)), (.7, (.16, .84, .80))]); l.new(t.outputs[0], r.inputs[0])
        v = noise(n, l, 2.6, 6, .7, 1.8, OFF); ab = n.new('ShaderNodeMath'); ab.operation = 'SUBTRACT'; l.new(v.outputs[0], ab.inputs[0]); ab.inputs[1].default_value = .5; a2 = n.new('ShaderNodeMath'); a2.operation = 'ABSOLUTE'; l.new(ab.outputs[0], a2.inputs[0])
        vr = ramp(n, [(.004, (1, 1, 1)), (.030, (0, 0, 0))]); l.new(a2.outputs[0], vr.inputs[0]); mx = n.new('ShaderNodeMix'); mx.data_type = 'RGBA'
        mask = n.new('ShaderNodeMath'); mask.operation = 'MULTIPLY'; l.new(vr.outputs[0], mask.inputs[0]); q = noise(n, l, 1.1, 2, .5, 0, OFF + 3); qr = ramp(n, [(.45, (0, 0, 0)), (.6, (1, 1, 1))]); l.new(q.outputs[0], qr.inputs[0]); l.new(qr.outputs[0], mask.inputs[1])
        l.new(mask.outputs[0], mx.inputs['Factor']); l.new(r.outputs[0], mx.inputs[6]); mx.inputs[7].default_value = (.10, .055, .025, 1); l.new(mx.outputs[2], I['Base Color']); I['Roughness'].default_value = .28; I['Subsurface Weight'].default_value = .25; I['Subsurface Scale'].default_value = .15; coat(.9, .06)
    elif what == 'jade':
        t = noise(n, l, 1.2, 5, .6, 1.6, OFF); r = ramp(n, [(.28, (.012, .10, .06)), (.55, (.07, .30, .17)), (.8, (.50, .70, .48))]); l.new(t.outputs[0], r.inputs[0]); l.new(r.outputs[0], I['Base Color'])
        I['Subsurface Weight'].default_value = .8; I['Subsurface Radius'].default_value = (.6, 1, .65); I['Subsurface Scale'].default_value = .35; I['Roughness'].default_value = .16; coat()
    elif what == 'pearl':
        lw = n.new('ShaderNodeLayerWeight'); lw.inputs[0].default_value = .45; r = ramp(n, [(0, (.96, .92, .87)), (.45, (.93, .83, .82)), (.75, (.74, .82, .92)), (1, (.86, .80, .66))]); l.new(lw.outputs['Facing'], r.inputs[0]); l.new(r.outputs[0], I['Base Color'])
        t = noise(n, l, 3, 4, .6, .6, OFF); bp = n.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .05; l.new(t.outputs[0], bp.inputs['Height']); l.new(bp.outputs[0], I['Normal'])
        I['Metallic'].default_value = .12; I['Subsurface Weight'].default_value = .5; I['Emission Color'].default_value = (.95, .86, .82, 1); I['Emission Strength'].default_value = .20; I['Subsurface Scale'].default_value = .4; I['Roughness'].default_value = .27; coat(.8, .08); I['Sheen Weight'].default_value = .2
    elif what == 'sandal':
        w = noise(n, l, .62, 6, .65, 3.0, OFF, (.18, 1, 1), 'ShaderNodeTexWave'); w.wave_type = 'RINGS'; w.rings_direction = 'X'; r = ramp(n, [(0, (.24, .085, .03)), (.5, (.42, .17, .06)), (1, (.58, .28, .11))]); l.new(w.outputs[0], r.inputs[0])
        f = noise(n, l, 26, 4, .7, 0, OFF, (.10, 1, 1)); mx = n.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = .65; l.new(r.outputs[0], mx.inputs[6]); fr = ramp(n, [(.35, (.35, .30, .26)), (.6, (1, 1, 1))]); l.new(f.outputs[0], fr.inputs[0]); l.new(fr.outputs[0], mx.inputs[7]); l.new(mx.outputs[2], I['Base Color'])
        bp = n.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .12; l.new(f.outputs[0], bp.inputs['Height']); l.new(bp.outputs[0], I['Normal']); I['Roughness'].default_value = .38; coat(.45, .18)
    return m

def drilled(o, r, length=6):
    bpy.ops.mesh.primitive_cylinder_add(vertices=48, radius=r, depth=length, rotation=(0, math.pi / 2, 0)); c = bpy.context.object
    md = o.modifiers.new('hole', 'BOOLEAN'); md.object = c; md.operation = 'DIFFERENCE'; bpy.context.view_layer.objects.active = o; bpy.ops.object.modifier_apply(modifier='hole'); bpy.data.objects.remove(c)

def inclusions(rad, k=1.0):
    """what is found in real amber: round stress cracks that glitter, small plant pieces, air bubbles"""
    sm, n, l = mat('spangle'); b = n['Principled BSDF']; b.inputs['Metallic'].default_value = 1; b.inputs['Roughness'].default_value = .18; b.inputs['Base Color'].default_value = (1, .62, .18, 1)
    t = noise(n, l, 5, 5, .7, .8, OFF); r = ramp(n, [(.42, (0, 0, 0)), (.62, (.75, .75, .75))]); l.new(t.outputs[0], r.inputs[0]); l.new(r.outputs[0], b.inputs['Alpha'])
    dm, n, l = mat('plant'); n['Principled BSDF'].inputs['Base Color'].default_value = (.035, .010, .003, 1); n['Principled BSDF'].inputs['Roughness'].default_value = .7
    am, n, l = mat('air'); b = n['Principled BSDF']; b.inputs['Transmission Weight'].default_value = 1; b.inputs['Roughness'].default_value = 0; b.inputs['IOR'].default_value = 1 / 1.54; b.inputs['Base Color'].default_value = (1, 1, 1, 1)
    def inside(m=.82):
        while True:
            p = Vector((R.uniform(-1, 1), R.uniform(-1, 1), R.uniform(-1, 1)))
            if .2 < p.length < m and math.hypot(p.y, p.z) > .2: return p * rad
    for i in range(int(9 * k)):
        p = inside(.70); s = R.uniform(.10, .30) * rad; prim(bpy.ops.mesh.primitive_circle_add, sm, vertices=40, radius=s, fill_type='NGON', location=p, rotation=(R.uniform(0, 6), R.uniform(0, 6), R.uniform(0, 6)))
    for i in range(int(46 * k)):
        p = inside(.86); s = R.uniform(.008, .026) * rad; o = prim(bpy.ops.mesh.primitive_ico_sphere_add, dm, subdivisions=2, radius=s, location=p, rotation=(R.uniform(0, 6), R.uniform(0, 6), 0)); o.scale = (R.uniform(.7, 2.6), 1, R.uniform(.4, 1))
    for i in range(int(4 * k)):   # small twigs
        p = inside(.6); d = Vector((R.uniform(-1, 1), R.uniform(-1, 1), R.uniform(-1, 1))).normalized() * rad
        cu = bpy.data.curves.new('t', 'CURVE'); cu.dimensions = '3D'; cu.bevel_depth = .010 * rad; sp = cu.splines.new('POLY'); L = R.uniform(.18, .42); N = 9; sp.points.add(N - 1)
        q = p.copy()
        for j in range(N): sp.points[j].co = (*q, 1); sp.points[j].radius = 1 - j / N * .7; d += Vector((R.uniform(-.5, .5), R.uniform(-.5, .5), R.uniform(-.5, .5))) * rad * .6; q = q + d.normalized() * L * rad / N; q = q if q.length < .88 * rad else q * .9
        obj(cu, 'twig', dm)
    for i in range(int(14 * k)):
        p = inside(.8); prim(bpy.ops.mesh.primitive_uv_sphere_add, am, segments=24, ring_count=12, radius=R.uniform(.012, .042) * rad, location=p)

def area(loc, target, w, h, power, col):
    d = bpy.data.lights.new('a', 'AREA'); d.shape = 'RECTANGLE'; d.size = w; d.size_y = h; d.energy = power; d.color = col; o = bpy.data.objects.new('a', d); C.objects.link(o); o.location = loc
    o.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); return o
def panel(loc, target, w, h, power, col, soft=.55):
    m, n, l = mat('panel'); out = n['Material Output']; tc = n.new('ShaderNodeTexCoord'); mp = n.new('ShaderNodeMapping'); mp.inputs['Location'].default_value = (-1, -1, 0); mp.inputs['Scale'].default_value = (2, 2, 0); l.new(tc.outputs['UV'], mp.inputs[0])
    ln = n.new('ShaderNodeVectorMath'); ln.operation = 'LENGTH'; l.new(mp.outputs[0], ln.inputs[0]); mr = n.new('ShaderNodeMapRange'); mr.interpolation_type = 'SMOOTHSTEP'; mr.inputs['From Min'].default_value = 1; mr.inputs['From Max'].default_value = 1 - soft; l.new(ln.outputs['Value'], mr.inputs[0])
    e = n.new('ShaderNodeEmission'); e.inputs[0].default_value = (*col, 1); mu = n.new('ShaderNodeMath'); mu.operation = 'MULTIPLY'; l.new(mr.outputs[0], mu.inputs[0]); mu.inputs[1].default_value = power; l.new(mu.outputs[0], e.inputs[1])
    tr = n.new('ShaderNodeBsdfTransparent'); ad = n.new('ShaderNodeAddShader'); l.new(e.outputs[0], ad.inputs[0]); l.new(tr.outputs[0], ad.inputs[1]); l.new(ad.outputs[0], out.inputs['Surface'])
    o = prim(bpy.ops.mesh.primitive_plane_add, m, False, size=1, location=loc); o.scale = (w, h, 1); o.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); o.visible_camera = False; return o
def world(top, mid, low, k=1.0):
    w = bpy.data.worlds.new('w'); S.world = w; w.use_nodes = True; n = w.node_tree.nodes; l = w.node_tree.links; tc = n.new('ShaderNodeTexCoord'); sx = n.new('ShaderNodeSeparateXYZ'); l.new(tc.outputs['Generated'], sx.inputs[0])
    mr = n.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = -1; l.new(sx.outputs['Z'], mr.inputs[0]); r = ramp(n, [(0, low), (.5, mid), (1, top)]); l.new(mr.outputs[0], r.inputs[0]); l.new(r.outputs[0], n['Background'].inputs[0]); n['Background'].inputs[1].default_value = k
def lights(warm=1.0):
    see = what == 'amber'
    k = panel((-3.0, -4.6, 4.2), (0, 0, 0), 3.4, 2.4, 13 if see else 14, (1, .97, .92), .7); k.visible_transmission = not see
    a = area((3.4, 2.6, -3.0), (0, 0, 0), 2.2, 2.2, 620 * warm if see else 330, (1, .70, .36) if see else (1, .85, .66)); a.visible_transmission = False; a.visible_glossy = False
    a = area((.4, 4.4, 3.4), (0, 0, 0), 3.4, 1.4, 380 * warm if see else 300, (1, .86, .62) if see else (.85, .92, 1)); a.visible_transmission = False; a.visible_glossy = False
    p = panel((.4, 4.6, 3.6), (0, 0, 0), 4.4, 1.8, 2.2, (.85, .92, 1), .9); p.visible_transmission = False
    p = panel((4.8, -2.2, 1.2), (0, 0, 0), .9, 4.2, 4, (.66, .80, 1), .8); p.visible_transmission = False
    if see: world((1.7, .98, .36), (.70, .36, .11), (.09, .03, .008), 1.0)
    else: world((.10, .13, .20), (.20, .16, .13), (.10, .06, .035), .9)
def camera(scale, x=0, z=0):
    d = bpy.data.cameras.new('c'); d.type = 'ORTHO'; d.ortho_scale = scale; o = bpy.data.objects.new('c', d); C.objects.link(o); o.location = (x, -12, z); o.rotation_euler = (math.pi / 2, 0, 0); S.camera = o
part = sys.argv[5] if len(sys.argv) > 5 else 'bead'; W = H = size
if part == 'bead':
    lights(); o = prim(bpy.ops.mesh.primitive_uv_sphere_add, body(), segments=128, ring_count=64, radius=1); o.rotation_euler = (var * 1.9, 0, 0); bpy.context.view_layer.update()
    drilled(o, .06); bpy.ops.object.shade_smooth()
    if what == 'amber':
        inclusions(1); d = bpy.data.lights.new('core', 'POINT'); d.energy = 22; d.color = (1, .72, .28); d.shadow_soft_size = .16; q = bpy.data.objects.new('core', d); C.objects.link(q); q.location = (.42, .25, -.50); q.visible_transmission = False; q.visible_glossy = False; q.visible_camera = False
    camera(2.06)

def lathe(pts, m, axis='X', seg=96, name='l'):
    """turns a profile (position along the axis, radius)"""
    v = []; f = []
    for p, r in pts:
        for k in range(seg):
            a = 2 * math.pi * k / seg; v.append((p, r * math.cos(a), r * math.sin(a)) if axis == 'X' else (r * math.cos(a), r * math.sin(a), p))
    for i in range(len(pts) - 1):
        for k in range(seg): f.append((i * seg + k, i * seg + (k + 1) % seg, (i + 1) * seg + (k + 1) % seg, (i + 1) * seg + k))
    me = bpy.data.meshes.new(name); me.from_pydata(v, [], f); me.update(); o = obj(me, name, m); bpy.context.view_layer.objects.active = o; o.select_set(True); bpy.ops.object.shade_smooth(); o.select_set(False)
    md = o.modifiers.new('n', 'WEIGHTED_NORMAL') if False else None; return o
def balls(n, r, rad, m, x, axis='X', sc=(1, 1, 1), turn=0):
    for k in range(n):
        a = 2 * math.pi * (k + turn) / n; loc = (x, rad * math.cos(a), rad * math.sin(a)) if axis == 'X' else (rad * math.cos(a), rad * math.sin(a), x)
        o = prim(bpy.ops.mesh.primitive_uv_sphere_add, m, segments=20, ring_count=12, radius=r, location=loc); o.scale = sc; o.rotation_euler = (a, 0, 0) if axis == 'X' else (0, 0, a)
def smooth(pts, n=6):
    """rounds a profile (Catmull-Rom)"""
    q = [pts[0]] + pts + [pts[-1]]; out = []
    for i in range(1, len(q) - 2):
        for j in range(n):
            t = j / n; a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
            out.append(tuple(.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3) for k in (0, 1)))
    return out + [pts[-1]]
def gold_lights():
    k = panel((-3, -4.6, 4.2), (0, 0, 0), 3.6, 2.8, 15, (1, .97, .92), .7); panel((3.6, -4.2, -1.6), (0, 0, 0), 2.2, 4.4, 1.6, (1, .80, .55), .8); panel((0, -5, -4), (0, 0, 0), 5, 1.6, .8, (.6, .75, 1), .9); area((0, 4, 4), (0, 0, 0), 3, 2, 260, (1, .9, .75)); world((.62, .62, .66), (.34, .27, .20), (.12, .07, .04), 1.0)
if part == 'spacer':
    gold_lights(); g = gold(); lathe(smooth([(-.17, .16), (-.17, .40), (-.13, .47), (-.09, .43), (0, .415), (.09, .43), (.13, .47), (.17, .40), (.17, .16)], 5), g)
    balls(30, .040, .480, g, -.13); balls(30, .040, .480, g, .13, turn=.5); balls(11, .075, .425, g, 0, sc=(.9, 1, 1.05)); balls(11, .030, .455, g, 0, turn=.5)
    W, H = size // 2, size; camera(1.12)
if part == 'marker':
    gold_lights(); g = gold(); N = 14; v = []; f = []; A = 48; B = 168
    for i in range(A + 1):
        x = -math.cos(math.pi * i / A); r0 = math.sin(math.pi * i / A)
        for k in range(B): a = 2 * math.pi * k / B; r = r0 * (.90 + .10 * abs(math.sin(N * a / 2)) ** .6 * min(1, r0 * 1.3)); v.append((x * .90, r * math.cos(a) * .98, r * math.sin(a) * .98))
    for i in range(A):
        for k in range(B): f.append((i * B + k, i * B + (k + 1) % B, (i + 1) * B + (k + 1) % B, (i + 1) * B + k))
    me = bpy.data.meshes.new('m'); me.from_pydata(v, [], f); me.update(); o = obj(me, 'm', g); bpy.context.view_layer.objects.active = o; o.select_set(True); bpy.ops.object.shade_smooth(); o.select_set(False)
    lathe(smooth([(-.24, .93), (-.20, 1.0), (-.15, .97), (0, .955), (.15, .97), (.20, 1.0), (.24, .93)], 5), g); balls(44, .030, 1.0, g, -.20); balls(44, .030, 1.0, g, .20)
    what = 'firuza'; stone = body(); balls(16, .125, .955, stone, 0, sc=(.95, .8, 1.05)); balls(16, .035, .985, g, 0, turn=.5); lathe(smooth([(-.98, .1), (-.96, .30), (-.90, .36), (-.84, .30)], 5), g); lathe(smooth([(.98, .1), (.96, .30), (.90, .36), (.84, .30)], 5), g); what = 'gold'
    camera(2.12)
if part == 'imam':
    lights(); g = gold(); bm = body(); o = lathe(smooth([(-1.02, .20), (-.96, .30), (-.70, .43), (-.30, .52), (.10, .50), (.55, .39), (.92, .26), (1.0, .20)], 8), bm, 'Z')
    if what == 'amber':
        lathe([(-1.0, .05), (1.0, .05)], g, 'Z'); inclusions(.46, .7); d = bpy.data.lights.new('core', 'POINT'); d.energy = 5; d.color = (1, .72, .28); d.shadow_soft_size = .1; q = bpy.data.objects.new('core', d); C.objects.link(q); q.location = (.16, .12, -.42); q.visible_transmission = False; q.visible_glossy = False
    lathe(smooth([(.86, .30), (.92, .34), (1.00, .32), (1.08, .24), (1.20, .19), (1.27, .25), (1.35, .26), (1.42, .20), (1.52, .11), (1.60, .13), (1.66, .10), (1.70, .02)], 6), g, 'Z'); balls(18, .032, .345, g, .925, 'Z')
    lathe(smooth([(-.88, .34), (-.95, .38), (-1.04, .36), (-1.13, .27), (-1.24, .21), (-1.31, .27), (-1.40, .28), (-1.48, .21), (-1.58, .12), (-1.66, .14), (-1.72, .02)], 6), g, 'Z'); balls(20, .034, .385, g, -.955, 'Z')
    W, H = int(size * .36), size; camera(3.52)
if part == 'tassel':
    gold_lights(); g = gold(); lathe(smooth([(1.62, .02), (1.58, .13), (1.48, .17), (1.38, .12), (1.30, .11), (1.22, .20), (1.10, .27), (.95, .31), (.84, .35), (.78, .36), (.74, .30)], 6), g, 'Z'); balls(22, .034, .355, g, .80, 'Z')
    m, n, l = mat('silk'); b = n['Principled BSDF']; b.inputs['Base Color'].default_value = (.80, .50, .17, 1); b.inputs['Roughness'].default_value = .42; b.inputs['Sheen Weight'].default_value = .5; b.inputs['Metallic'].default_value = .25
    oi = n.new('ShaderNodeObjectInfo'); r = ramp(n, [(0, (.44, .22, .055)), (.5, (.78, .47, .15)), (1, (.98, .76, .38))]); l.new(oi.outputs['Random'], r.inputs[0]); l.new(r.outputs[0], b.inputs['Base Color'])
    for i in range(620):
        a = R.uniform(0, 6.283); q = math.sqrt(R.random()); r0 = .27 * q; sp = R.uniform(.9, 1.25); r1 = r0 * 1.75 * sp + .02; L = R.uniform(2.12, 2.36); ph = R.uniform(0, 6.28); amp = R.uniform(.004, .022)
        cu = bpy.data.curves.new('h', 'CURVE'); cu.dimensions = '3D'; cu.bevel_depth = .0115; cu.bevel_resolution = 1; pl = cu.splines.new('POLY'); N = 15; pl.points.add(N - 1)
        for j in range(N):
            t = j / (N - 1); rr = r0 + (r1 - r0) * (1 - (1 - t) ** 2.2); w = amp * math.sin(ph + t * 9) * t; pl.points[j].co = (rr * math.cos(a) + w, rr * math.sin(a) + w * .6, .80 - t * L, 1); pl.points[j].radius = 1 - .35 * t
        obj(cu, 'h', m)
    W, H = int(size * .42), size; camera(3.36, 0, .02)
if part == 'spacer' or part == 'marker': pass
S.render.resolution_x, S.render.resolution_y = W, H; S.render.filepath = f'/home/claude/art/out/{part}_{what}_{var}.png'; bpy.ops.render.render(write_still=True)
