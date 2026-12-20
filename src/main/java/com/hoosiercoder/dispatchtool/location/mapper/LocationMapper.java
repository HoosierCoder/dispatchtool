package com.hoosiercoder.dispatchtool.location.mapper;

import com.hoosiercoder.dispatchtool.customer.entity.Customer;
import com.hoosiercoder.dispatchtool.location.dto.LocationDTO;
import com.hoosiercoder.dispatchtool.location.entity.Location;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Author: HoosierCoder
 *
 */
@Mapper(componentModel = "spring")
public interface LocationMapper {
    @Mapping(target = "tenantId", ignore = true) // Set by service layer
    @Mapping(target = "customer", ignore = true) // Managed by service layer
    Location locationDtoToLocation(LocationDTO locationDTO);

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", expression = "java(formatCustomerName(location.getCustomer()))")
    LocationDTO locationToLocationDto(Location location);

    default String formatCustomerName(Customer customer) {
        if (customer == null) {
            return null;
        }
        String first = customer.getFirstName() != null ? customer.getFirstName().trim() : "";
        String last = customer.getLastName() != null ? customer.getLastName().trim() : "";
        String company = customer.getCompanyName() != null ? customer.getCompanyName().trim() : "";

        String personName;
        if (first.isEmpty()) {
            personName = last;
        } else {
            personName = last.isEmpty() ? first : first + " " + last;
        }

        if (!company.isEmpty() && !personName.isEmpty()) {
            return personName + " (" + company + ")";
        } else if (!company.isEmpty()) {
            return company;
        } else {
            return personName.isEmpty() ? null : personName;
        }
    }
}
