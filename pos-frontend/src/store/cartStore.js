import { create } from 'zustand';
import toast from 'react-hot-toast';

export const useCartStore = create((set, get) => ({
    carrito: [],
    modoVenta: 'PUBLICO',
    empleadoComprador: null,

    setModoVenta: (modo, empleado = null) => set({ modoVenta: modo, empleadoComprador: empleado }),

    agregarProducto: (producto) => {
        const { carrito } = get();
        
        if (producto.fechaCaducidad) {
            const hoy = new Date();
            hoy.setHours(0, 0, 0, 0);
            const fechaVencimiento = new Date(producto.fechaCaducidad + 'T00:00:00');
            if (fechaVencimiento < hoy) {
                return toast.error(`El producto ${producto.nombre} está caducado y no puede venderse.`);
            }
        }

        const existe = carrito.find(item => item.codigoBarras === producto.codigoBarras);

        if (existe) {
            if (existe.cantidad < producto.stock) {
                set({
                    carrito: carrito.map(item => 
                        item.codigoBarras === producto.codigoBarras 
                        ? { ...item, cantidad: item.cantidad + 1 } : item
                    )
                });
            } else {
                toast.error(`Stock máximo alcanzado para ${producto.nombre}`);
            }
        } else {
            if (producto.stock > 0) {
                set({ carrito: [...carrito, { ...producto, cantidad: 1 }] });
            } else {
                toast.error("No hay stock disponible.");
            }
        }
    },

    eliminarProducto: (codigoBarras) => {
        set({ carrito: get().carrito.filter(item => item.codigoBarras !== codigoBarras) });
    },

    actualizarCantidad: (codigoBarras, nuevaCantidad) => {
        set({
            carrito: get().carrito.map(item => 
                item.codigoBarras === codigoBarras ? { ...item, cantidad: nuevaCantidad } : item
            )
        });
    },

    limpiarCarrito: () => set({ carrito: [], modoVenta: 'PUBLICO', empleadoComprador: null }),

    obtenerTotal: () => {
        const { carrito, modoVenta } = get();
        
        const hoy = new Date();
        const esLunes = hoy.getDay() === 1;

        let totalBase = 0;
        let totalDescuento = 0;
        let totalGravadoConIva = 0;
        let totalExentoTasaCero = 0;

        carrito.forEach(item => {
            const precioAUsar = modoVenta === 'EMPLEADO' ? item.precioEmpleado : item.precioInvitado;
            const precioUnitario = parseFloat(precioAUsar) || 0;
            const cant = parseInt(item.cantidad) || 0;
            const subtotalLinea = precioUnitario * cant;

            let descLinea = 0;
            if (esLunes && modoVenta === 'PUBLICO') {
                descLinea = subtotalLinea * 0.15;
            }

            const totalLineaConDesc = subtotalLinea - descLinea;

            totalBase += subtotalLinea;
            totalDescuento += descLinea;

            const tasa = parseFloat(item.tasaIva);
            if (tasa > 0) {
                totalGravadoConIva += totalLineaConDesc;
            } else {
                totalExentoTasaCero += totalLineaConDesc;
            }
        });

        const totalFinal = Math.max(0, totalBase - totalDescuento);
        const baseGravada16 = totalGravadoConIva / 1.16;
        const iva16 = totalGravadoConIva - baseGravada16;

        return {
            subtotal: parseFloat(totalBase.toFixed(2)),
            descuento: parseFloat(totalDescuento.toFixed(2)),
            baseGravable16: parseFloat(baseGravada16.toFixed(2)),
            iva16: parseFloat(iva16.toFixed(2)),
            exentoTasaCero: parseFloat(totalExentoTasaCero.toFixed(2)),
            totalFinal: parseFloat(totalFinal.toFixed(2))
        };
    }
}));