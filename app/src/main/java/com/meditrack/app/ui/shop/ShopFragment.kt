package com.meditrack.app.ui.shop

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.meditrack.app.R
import com.meditrack.app.data.CatalogMedicine
import com.meditrack.app.data.MedicineCatalog
import com.meditrack.app.data.ShopCategory
import com.meditrack.app.databinding.DialogShopCartBinding
import com.meditrack.app.databinding.FragmentShopBinding
import com.meditrack.app.databinding.ItemCartLineBinding
import com.meditrack.app.ui.help.HelpActivity
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ShopFragment : Fragment(R.layout.fragment_shop) {

    private var _binding: FragmentShopBinding? = null
    private val binding get() = _binding!!
    private val vm: ShopViewModel by activityViewModels()

    private lateinit var adapter: ShopAdapter
    private var selectedCategory: ShopCategory? = null
    private var ignoreSearchChanges = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentShopBinding.bind(view)

        adapter = ShopAdapter { item ->
            vm.addToCart(item)
        }
        binding.rvShop.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvShop.adapter = adapter

        setupSearch()
        setupChips()
        binding.btnHelp.setOnClickListener {
            startActivity(Intent(requireContext(), HelpActivity::class.java))
        }
        binding.btnOrders.setOnClickListener { showOrders() }
        binding.cartBar.setOnClickListener { showCart() }
        binding.btnViewCart.setOnClickListener { showCart() }

        applyFilter()
        observeCart()
    }

    private fun setupSearch() {
        val suggestions = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            MedicineCatalog.suggestionLabels()
        )
        binding.etShopSearch.setAdapter(suggestions)
        binding.etShopSearch.threshold = 1
        binding.etShopSearch.setOnItemClickListener { parent, _, position, _ ->
            val picked = parent.getItemAtPosition(position) as String
            ignoreSearchChanges = true
            binding.etShopSearch.setText(picked, false)
            binding.etShopSearch.setSelection(picked.length)
            ignoreSearchChanges = false
            applyFilter()
            hideKeyboard()
        }
        binding.etShopSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (!ignoreSearchChanges) applyFilter()
            }
        })
    }

    private fun setupChips() {
        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.chipPain -> ShopCategory.PAIN
                R.id.chipCold -> ShopCategory.COLD
                R.id.chipDigestion -> ShopCategory.DIGESTION
                R.id.chipVitamins -> ShopCategory.VITAMINS
                R.id.chipFirstAid -> ShopCategory.FIRST_AID
                R.id.chipRx -> ShopCategory.PRESCRIPTION
                else -> null
            }
            applyFilter()
        }
    }

    private fun applyFilter() {
        if (_binding == null) return
        val results = MedicineCatalog.search(binding.etShopSearch.text?.toString().orEmpty(), selectedCategory)
        adapter.submitList(results)
        binding.tvShopEmpty.isVisible = results.isEmpty()
    }

    private fun observeCart() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.cart.collect { cart ->
                    val count = cart.values.sum()
                    binding.cartBar.isVisible = count > 0
                    if (count > 0) {
                        binding.tvCartSummary.text = resources.getQuantityString(
                            R.plurals.shop_cart_summary,
                            count,
                            count,
                            vm.cartTotal
                        )
                    }
                }
            }
        }
    }

    private fun showCart() {
        val dialog = BottomSheetDialog(requireContext())
        val cartBinding = DialogShopCartBinding.inflate(layoutInflater)
        dialog.setContentView(cartBinding.root)

        fun render() {
            cartBinding.cartItems.removeAllViews()
            val cart = vm.cart.value
            if (cart.isEmpty()) {
                dialog.dismiss()
                return
            }
            cart.forEach { (id, quantity) ->
                val item = MedicineCatalog.find(id) ?: return@forEach
                val line = ItemCartLineBinding.inflate(
                    layoutInflater,
                    cartBinding.cartItems,
                    false
                )
                line.tvCartLineName.text = item.name
                line.tvQty.text = quantity.toString()
                line.tvCartLinePrice.text = getString(
                    R.string.shop_price,
                    item.price * quantity
                )
                line.btnMinus.setOnClickListener {
                    vm.decrement(id)
                    render()
                }
                line.btnPlus.setOnClickListener {
                    vm.increment(id)
                    render()
                }
                cartBinding.cartItems.addView(line.root)
            }
            cartBinding.tvCartTotal.text = getString(R.string.shop_price, vm.cartTotal)
        }

        render()
        cartBinding.btnClearCart.setOnClickListener {
            vm.clearCart()
            dialog.dismiss()
        }
        cartBinding.btnPlaceOrder.setOnClickListener {
            val order = vm.placeOrder()
            if (order != null) {
                dialog.dismiss()
                Toast.makeText(
                    requireContext(),
                    R.string.shop_order_placed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        dialog.show()
    }

    private fun showOrders() {
        val orders = vm.orders.value
        if (orders.isEmpty()) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.shop_orders_title)
                .setMessage(R.string.shop_no_orders)
                .setPositiveButton(R.string.close, null)
                .show()
            return
        }
        val formatter = DateTimeFormatter.ofPattern("d MMM, h:mm a")
        val text = buildString {
            orders.forEachIndexed { index, order ->
                if (index > 0) append("\n\n")
                val date = Instant.ofEpochMilli(order.placedAt)
                    .atZone(ZoneId.systemDefault())
                    .format(formatter)
                append(date)
                append(" · ")
                append(getString(R.string.shop_price, order.total))
                append('\n')
                order.lines.forEach { line ->
                    append(
                        getString(
                            R.string.shop_order_line,
                            line.quantity,
                            line.name
                        )
                    )
                    append('\n')
                }
            }
        }.trimEnd()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.shop_orders_title)
            .setMessage(text)
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun hideKeyboard() {
        val imm = requireContext()
            .getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return
        imm.hideSoftInputFromWindow(binding.etShopSearch.windowToken, 0)
        binding.etShopSearch.clearFocus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
