package com.example.t2ejercicio2rel1

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    data class Ejercicios(val nombre:String,val serie:Int,val repeticiones:Int){
        override fun toString():String{
            return "Del ejercicio $nombre has hecho unas $serie series y $repeticiones repeticiones "
        }
    }
    private val Ejercicio = mutableListOf<Ejercicios>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        // TODO 1: localizar las vistas por su ID.
        // TODO 2: crear el modelo y la colección cuando proceda.
        // TODO 3: registrar eventos y realizar validaciones.
        // TODO 4: separar cálculos y devolver resultados.
        // TODO 5: actualizar la interfaz sin cerrar la aplicación.
        val ejercicio = findViewById<EditText>(R.id.etEjercicio)
        val serie = findViewById<EditText>(R.id.etSeries)
        val repeticiones = findViewById<EditText>(R.id.etRepeticiones)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val tvResumen = findViewById<TextView>(R.id.tvResumen)
        val lvEjercicios = findViewById<ListView>(R.id.lvEjercicios)
        val adaptador = ArrayAdapter(
            this, android.R.layout.simple_list_item_1, Ejercicio
        )
        fun refrescar() {
            adaptador.notifyDataSetChanged()
        }
        fun totalRepeticiones(Ejercicios: List<Ejercicios>):Int{
            return 1
        }
        btnAgregar.setOnClickListener {
            val Ejercicio=ejercicio.text.toString().trim()
            val serie =serie.text.toString().toIntOrNull()
            val repeticiones =repeticiones.text.toString().toIntOrNull()
            if(Ejercicio.isBlank()){
                tvResumen.text = "El campo Ejercicio es obligatorio"
            }else if(serie==null||repeticiones==null){
                tvResumen.text = "Todos los campos son obligatorios"
            }
        }
    }
}
