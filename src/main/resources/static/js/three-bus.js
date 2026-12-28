// ==============================================================================
// Lazy-Loaded Three.js 3D Luxury Coach Visualization with 2D Fallback & Reduced Motion
// ==============================================================================

(function () {
    let renderer = null;
    let animFrame = null;

    function show2DFallback(reason) {
        const container = document.getElementById('hero-3d-stage');
        const fallback = document.getElementById('hero-2d-fallback');
        const canvas = document.getElementById('hero-bus-canvas');
        if (canvas) canvas.style.display = 'none';
        if (fallback) fallback.style.display = 'flex';
        if (animFrame) cancelAnimationFrame(animFrame);
        if (renderer) {
            try { renderer.dispose(); } catch (e) {}
            renderer = null;
        }
        if (container && reason) {
            container.setAttribute('data-render-mode', reason);
        }
    }

    function startThreeScene() {
        const stage = document.getElementById('hero-3d-stage');
        const canvas = document.getElementById('hero-bus-canvas');
        const fallback = document.getElementById('hero-2d-fallback');
        if (!stage || !canvas) return;

        if (typeof isReducedMotionPreferred === 'function' && isReducedMotionPreferred()) {
            show2DFallback('reduced-motion');
            return;
        }

        if (!window.THREE) {
            show2DFallback('no-webgl-lib');
            return;
        }

        try {
            const gl = canvas.getContext('webgl') || canvas.getContext('experimental-webgl');
            if (!gl) {
                show2DFallback('no-webgl');
                return;
            }
        } catch (e) {
            show2DFallback('no-webgl');
            return;
        }

        canvas.style.display = 'block';
        if (fallback) fallback.style.display = 'none';

        const THREE = window.THREE;
        const width = stage.clientWidth || 420;
        const height = stage.clientHeight || 280;

        const scene = new THREE.Scene();
        const camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
        camera.position.set(5.4, 2.7, 6.2);
        camera.lookAt(0, 0.6, 0);

        renderer = new THREE.WebGLRenderer({ canvas: canvas, alpha: true, antialias: true });
        renderer.setSize(width, height);
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));

        // Lights
        const ambient = new THREE.AmbientLight(0xffffff, 0.85);
        scene.add(ambient);
        const dirLight = new THREE.DirectionalLight(0xffffff, 1.1);
        dirLight.position.set(6, 10, 7);
        scene.add(dirLight);

        // Bus Group
        const bus = new THREE.Group();

        // Main Coach Body
        const bodyGeo = new THREE.BoxGeometry(4.4, 1.45, 1.75);
        const bodyMat = new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.25, metalness: 0.15 });
        const body = new THREE.Mesh(bodyGeo, bodyMat);
        body.position.y = 1.05;
        bus.add(body);

        // Red Stripe Accent
        const stripeGeo = new THREE.BoxGeometry(4.44, 0.34, 1.77);
        const stripeMat = new THREE.MeshStandardMaterial({ color: 0xd84e55, roughness: 0.35 });
        const stripe = new THREE.Mesh(stripeGeo, stripeMat);
        stripe.position.y = 0.72;
        bus.add(stripe);

        // Roof AC Pod
        const acGeo = new THREE.BoxGeometry(2.1, 0.18, 1.15);
        const acMat = new THREE.MeshStandardMaterial({ color: 0xe2e8f0, roughness: 0.4 });
        const ac = new THREE.Mesh(acGeo, acMat);
        ac.position.set(-0.2, 1.85, 0);
        bus.add(ac);

        // Windshield + Side Windows
        const winMat = new THREE.MeshStandardMaterial({ color: 0x0f172a, roughness: 0.1, metalness: 0.65 });
        const frontGlass = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.72, 1.54), winMat);
        frontGlass.position.set(2.2, 1.25, 0);
        bus.add(frontGlass);

        const sideWindows = new THREE.Mesh(new THREE.BoxGeometry(3.6, 0.48, 1.79), winMat);
        sideWindows.position.set(-0.1, 1.32, 0);
        bus.add(sideWindows);

        // Headlights
        const lightMat = new THREE.MeshBasicMaterial({ color: 0xfef08a });
        [-0.58, 0.58].forEach(z => {
            const lamp = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.14, 0.24), lightMat);
            lamp.position.set(2.21, 0.58, z);
            bus.add(lamp);
        });

        // 4 Wheels
        const wheelGeo = new THREE.CylinderGeometry(0.36, 0.36, 0.22, 20);
        wheelGeo.rotateX(Math.PI / 2);
        const wheelMat = new THREE.MeshStandardMaterial({ color: 0x1e293b, roughness: 0.7 });
        const hubMat = new THREE.MeshStandardMaterial({ color: 0xcbd5e1, metalness: 0.7 });
        const wheelPositions = [
            [-1.35, 0.36, 0.85], [1.35, 0.36, 0.85],
            [-1.35, 0.36, -0.85], [1.35, 0.36, -0.85]
        ];
        wheelPositions.forEach(([x, y, z]) => {
            const tire = new THREE.Mesh(wheelGeo, wheelMat);
            tire.position.set(x, y, z);
            bus.add(tire);
            const hub = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.18, 0.24, 14).rotateX(Math.PI / 2), hubMat);
            hub.position.set(x, y, z);
            bus.add(hub);
        });

        // Highway Road Ribbon
        const road = new THREE.Mesh(
            new THREE.BoxGeometry(8, 0.06, 2.8),
            new THREE.MeshStandardMaterial({ color: 0x1e293b, roughness: 0.9 })
        );
        road.position.y = -0.03;
        scene.add(road);

        scene.add(bus);

        let angle = -0.35;
        function animate() {
            if (!renderer) return;
            animFrame = requestAnimationFrame(animate);
            angle += 0.0045;
            bus.rotation.y = Math.sin(angle) * 0.45 - 0.3;
            bus.position.y = Math.sin(angle * 3) * 0.03;
            renderer.render(scene, camera);
        }
        animate();

        window.addEventListener('resize', () => {
            if (!renderer || !stage) return;
            const w = stage.clientWidth || 420;
            const h = stage.clientHeight || 280;
            camera.aspect = w / h;
            camera.updateProjectionMatrix();
            renderer.setSize(w, h);
        });
    }

    function lazyLoadThreeAndInit() {
        if (typeof isReducedMotionPreferred === 'function' && isReducedMotionPreferred()) {
            show2DFallback('reduced-motion');
            return;
        }
        if (window.THREE) {
            startThreeScene();
            return;
        }
        const script = document.createElement('script');
        script.src = 'https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js';
        script.async = true;
        script.onload = startThreeScene;
        script.onerror = () => show2DFallback('cdn-unavailable');
        document.body.appendChild(script);
    }

    window.addEventListener('busbooker:motionchange', (e) => {
        if (e.detail && e.detail.reduced) {
            show2DFallback('user-toggled');
        } else {
            lazyLoadThreeAndInit();
        }
    });

    document.addEventListener('DOMContentLoaded', () => {
        if (document.getElementById('hero-3d-stage')) {
            if ('requestIdleCallback' in window) {
                requestIdleCallback(lazyLoadThreeAndInit, { timeout: 600 });
            } else {
                setTimeout(lazyLoadThreeAndInit, 120);
            }
        }
    });
})();
